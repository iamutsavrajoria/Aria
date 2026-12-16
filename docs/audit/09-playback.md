# Playback engine (Media3 service, queue, focus, errors, offline, cast, lyrics)

**Score: 58/100** – Playback is feature-rich and many failure paths are thought through (429/503 backoff, addon-to-YouTube fallback, cache-source claim, crossfade truncation of the outgoing playlist). But the service re-implements things Media3 already does (audio focus), has several state-loss bugs on restart (shuffle, cleared queue), does heavy work on the main thread (queue serialisation, blocking DataStore reads while building players), throws away cached audio on any network blip, and has a settings default that contradicts runtime behaviour. Nothing here was run: no device, no Gradle. To reach 100: delegate focus to ExoPlayer, make persistence atomic and off-main, fix the restore path (shuffle, empty queue), stop clearing cache on offline errors, resolve the Android 12-16 foreground-service questions on a real device, and cover the service with instrumented tests (the repo has unit tests only for helpers, not for MusicService behaviour).

**Coverage:** Read line by line in `app/src/main/kotlin/com/aria/music/playback/MusicService.kt`: 440-1570 (fields, onCreate, restore), 1853-2300 (player build, focus, retry, notification), 2348-2500, 2745-3045 (queue ops), 3099-3445 (loudness, transitions), 3563-4440 (state callbacks, error handling, data source), 4440-5100 (silence skip, stream resolver factory), 5095-5600 (stats, persist, onDestroy, onTaskRemoved, getStreamUrl), 5654-6530 (crossfade, automix, beat analysis). Also `SleepTimer.kt`, `AndroidManifest.xml`. Grepped only: MiniPlayer, widget receivers, MediaLibrarySessionCallback (2828 lines, **not read**), DownloadUtil/ExoDownloadService/ChunkedDataSource, YTPlayerUtils, CastConnectionHandler (gms, 1189 lines), lyrics modules, equalizer/USB code. Media3 source page for `MediaSessionService.onTaskRemoved` could not be fetched (permission prompt timed out), so Media3 behaviour claims below are marked Suspected unless noted. Media3 version in use: 1.7.1 (`gradle/libs.versions.toml:12`), targetSdk 36, minSdk 26.

## Findings

### PLAY-01 · Medium · Code-read · Shuffle mode and shuffle order are lost on every app restart
- **Problem:** On service start the saved shuffle flag is applied (`player.shuffleModeEnabled = dataStore.get(ShuffleModeKey)`), then the queue restore calls `playQueue()`, which forces shuffle off unless "persistent shuffle across queues" is on (default false). The listener is already attached, so `onShuffleModeEnabledChanged(false)` also writes `ShuffleModeKey = false`, destroying the saved preference. The saved `shuffledIndices` are then ignored because the `if (player.shuffleModeEnabled)` branch that consumes them is never entered. Saved `PersistPlayerState.shuffleModeEnabled/repeatMode/playWhenReady` are written but never read back.
- **Evidence:** `MusicService.kt:869` (listener added), `:906-910` (shuffle restored), `:1488-1492` (restore via playQueue), `:2371-2375` (`if (!persistShuffleAcrossQueues) player.shuffleModeEnabled = false`), `:2467-2476` (restoredShuffledIndices only used when shuffle on), `:3789-3791` (writes ShuffleModeKey), `:1479-1481` (only `volume` read from saved state).
- **User impact:** User shuffles an album, closes the app, reopens: queue is back in order, shuffle button is off, and the setting is permanently cleared.
- **Fix:** Add a `isRestore` parameter (or a separate `restoreQueue` path) so `playQueue(..., restoredShuffledIndices != null)` skips the `shuffleModeEnabled = false` branch; apply `persistPlayerState.shuffleModeEnabled` before `setMediaItems` and set the shuffle order after items exist.
- **Effort:** S   **Depends on:** none
- **Done when:** Test: shuffle on, play track 3 of 10, kill process, restart: shuffle still on, same upcoming order, `ShuffleModeKey` still true.

### PLAY-02 · Medium · Code-read · Any playback error wipes the song's cached audio first, even when simply offline
- **Problem:** `onPlayerError` calls `performAggressiveCacheClear(mediaId)` (removes the song's player-cache resource, URL cache and decryption cache) before it classifies the error. The offline branch (`!isNetworkConnected` -> wait for network) comes after it, so driving through a tunnel deletes the bytes already buffered for the current track and forces a full re-download on reconnect. Also `isCacheOrStreamCorruptionError` includes `ERROR_CODE_IO_UNSPECIFIED` and is tested before the offline check, so an offline `IO_UNSPECIFIED` is treated as an expired URL (3 immediate retries, then stop) instead of waiting for connectivity.
- **Evidence:** `MusicService.kt:4018-4020` (clear first), `:4034-4038` (corruption incl. IO_UNSPECIFIED before offline), `:4061-4065` (offline branch), `:3944-3948`.
- **User impact:** Flaky network = restarts the song from scratch, more data use, longer gaps; in offline mode a transient IO error can stop playback instead of waiting.
- **Fix:** Move the `!isNetworkConnected.value` check to the top (after the 429/503 branch) and only call `performAggressiveCacheClear` inside the 403/416/corruption branches. Do not treat `IO_UNSPECIFIED` as corruption when offline.
- **Effort:** S   **Depends on:** none
- **Done when:** Unit/instrumented test: simulate `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED` with network off; `playerCache.getCachedSpans(id)` unchanged and `waitingForNetworkConnection == true`.

### PLAY-03 · Medium · Code-read · Audio focus is hand-rolled; a denied request does not stop playback, so music can play over a phone call
- **Problem:** The player is built with `handleAudioFocus = false` and the service implements its own focus. `requestAudioFocus()` is called only after playback is already requested; when it returns false (e.g. during a call, or DELAYED with `setAcceptsDelayedFocusGain(true)`) nothing pauses the player. The resume logic also depends on `wasPlayingBeforeAudioFocusLoss = player.isPlaying`, which is false while buffering, so a loss during buffering is not recorded and the later GAIN does not resume; and a stale `true` flag resumes playback after the user paused manually in between.
- **Evidence:** `MusicService.kt:1889-1895` (`..., false)`), `:1932-1987` (handler), `:3683-3687` (`val focusGranted = requestAudioFocus(); if (focusGranted) openAudioEffectSession()` — result otherwise ignored), `:1989-1998`.
- **User impact:** Pressing play during a call plays over the call audio; unreliable auto-resume after calls/assistant prompts.
- **Fix:** Use `setAudioAttributes(attrs, /*handleAudioFocus=*/ true)` and delete `audioFocusRequest`, `handleAudioFocusChange`, `requestAudioFocus`, `abandonAudioFocus`, `wasPlayingBeforeAudioFocusLoss`. ExoPlayer then pauses with `PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS`, ducks, and resumes correctly. Keep `openAudioEffectSession` tied to `player.isPlaying`. Ref: https://developer.android.com/media/media3/exoplayer/audio-focus and https://developer.android.com/media/optimize/audio-focus
- **Effort:** M   **Depends on:** none
- **Done when:** On device: play, receive call, answer, hang up: music resumes once; press play during call: stays paused/suppressed.

### PLAY-04 · Medium · Code-read · "Stop music when app is swiped away" shows ON in settings but the runtime default is OFF
- **Problem:** The settings UI defaults the switch to `true`; the service and MainActivity read the same key with default `false`. A fresh install shows the toggle ON while behaving as OFF until the user flips it twice (the key is only written on change).
- **Evidence:** `ui/screens/settings/PlayerSettings.kt:195` (`rememberPreference(StopMusicOnTaskClearKey, defaultValue = true)`), `MusicService.kt:5318` (`dataStore.get(StopMusicOnTaskClearKey, false)`), `MainActivity.kt:361` (`false`).
- **User impact:** Settings lie; swiping the app away keeps playing although the switch says it should stop (or the reverse after a toggle).
- **Fix:** Define the default once in `constants` (e.g. `const val StopMusicOnTaskClearDefault = false`) and use it in all three places. Choose the value deliberately: Media3's own default keeps playback running.
- **Effort:** S   **Depends on:** none
- **Done when:** Fresh install: switch state equals actual behaviour in both states.

### PLAY-05 · Medium · Code-read · Whole queue is serialised on the MAIN thread, non-atomically, every 10 s and on every state change
- **Problem:** `scope` is `Dispatchers.Main`; `saveQueueToDisk()` runs `ObjectOutputStream.writeObject` for the full queue (plus automix and state) from the loops at 10 s and 30 s, from `onPlaybackStateChanged`, `onMediaItemTransition`, `onShuffleModeEnabledChanged`, `onRepeatModeChanged`. Files are opened with `outputStream()` (truncate then write): process death or low-memory kill mid-write leaves a corrupt file, which is then deleted on next start (queue lost). Java serialisation of a persisted class also breaks on any class change between versions (caught by `runCatching`, but silently drops the queue after an update).
- **Evidence:** `MusicService.kt:1519-1535` (loops), `:3616-3618`, `:3421-3423`, `:5165-5260` (writes), `:5225` (`filesDir.resolve(...).outputStream()`), `:2353` (`CoroutineScope(Dispatchers.Main + SupervisorJob())`).
- **User impact:** Jank/stutter in UI on large queues (radio of 500+ items, liked-songs queue), occasional lost queue after a crash.
- **Fix:** Snapshot the data on main (cheap list copy), then serialise on `Dispatchers.IO` through `AtomicFile` (`startWrite/finishWrite`); debounce to at most one write per 5 s except in `onTaskRemoved/onDestroy`. Consider a versioned format (JSON/protobuf) instead of `Serializable`.
- **Effort:** M   **Depends on:** none
- **Done when:** StrictMode shows no disk write on main during playback; kill -9 mid-save still restores the previous queue.

### PLAY-06 · Medium · Code-read · Clearing/stopping leaves the old queue on disk, so it comes back after restart
- **Problem:** `saveQueueToDisk` returns early when `player.mediaItemCount == 0`, so a queue that is emptied (clear all, stop and clear, swipe to dismiss if it clears items) never overwrites the saved file; the previous queue is restored next launch. `clearPersistedQueueFiles()` exists but is only called from specific actions.
- **Evidence:** `MusicService.kt:5171-5174` (`if (player.mediaItemCount == 0) return`), `:2045-2067` (separate clear function), restore at `:1421-1514`.
- **User impact:** User empties the queue; next launch the empty-looking player shows the old queue again.
- **Fix:** In `saveQueueToDisk`, when count is 0 and `queueRestored` is true, call `clearPersistedQueueFiles()` instead of returning.
- **Effort:** S   **Depends on:** PLAY-05
- **Done when:** Clear queue, kill app, relaunch: no restored queue.

### PLAY-07 · Medium · Code-read · Restoring the queue at launch calls `prepare()` and buffers up to 6 minutes of audio before the user presses play
- **Problem:** Restore uses `playQueue(..., playWhenReady=false)` which ends in `player.prepare()`. The load control is min=max=360 s buffer with `prioritizeTimeOverSizeThresholds(true)`, so ExoPlayer starts resolving the URL and downloading up to 6 min (YouTube opus ~5-6 MB; a lossless addon stream ~40 MB) just by opening the app. Crossfade prebuffer creates a second full player with the same load control, doubling this near the end of each track. Buffers live on the Java heap (hence `largeHeap=true` in the manifest).
- **Evidence:** `MusicService.kt:1488-1493`, `:2455-2464` (`setMediaItems`, `prepare`), `:1878-1885` (360_000 min/max, 150 ms start, 500 ms rebuffer), `:6089` (`createExoPlayer()` for prebuffer), `AndroidManifest.xml` `android:largeHeap="true"`.
- **User impact:** Mobile-data use and battery on each cold start; OOM risk with hi-res addon streams plus crossfade; 150/500 ms start thresholds can cause rebuffer loops on weak networks.
- **Fix:** Do not `prepare()` on restore (set items + seek only; call `prepare()` on first play), or at least limit restore prefetch; lower max buffer to ~60-90 s (min 30 s) and use bytes-based limits for lossless; raise `bufferForPlaybackAfterRebufferMs` to 2000-2500.
- **Effort:** S   **Depends on:** none
- **Done when:** Cold start with network log: no media requests until play is pressed; heap profile during crossfade stays under agreed budget.

### PLAY-08 · Medium · Code-read · "Stop after this song" sleep timer lets the next song start, then fades it
- **Problem:** `SleepTimer.pauseWhenSongEnd` acts in `onMediaItemTransition`, i.e. after the next track has already started; it then runs a 3 s fade and pauses, leaving the queue on the NEXT song at ~3 s. `onPlaybackStateChanged(ENDED)` is only hit on the last item.
- **Evidence:** `playback/src/main/kotlin/com/aria/music/playback/SleepTimer.kt:70-86` (`onMediaItemTransition` -> `fadeOutAndPause()`), `MusicService.kt:5707` (crossfade only skipped at the trigger moment).
- **User impact:** Falling asleep to "end of song": the next song audibly starts for ~3 s, and resume continues from the wrong track.
- **Fix:** Use `player.pauseAtEndOfMediaItems = true` (the service already does for queues, `MusicService.kt:2904-2908`) and clear the flag when the timer ends or is cancelled; also skip scheduling crossfade while `pauseWhenSongEnd` is set (`scheduleCrossfade`).
- **Effort:** S   **Depends on:** none
- **Done when:** Timer set to end of song: playback pauses exactly at the end of the current track with the next track selected at position 0.

### PLAY-09 · Medium · Suspected · Background retries and foreground-service state on Android 12-16 are fragile
- **Problem:** After an unrecoverable error the player goes IDLE and Media3 drops the foreground state; the service then restarts playback from coroutines (`retryJob`, `triggerRetry`, `handleRateLimitedError`) while the app may be in the background. On Android 12+ a background app may not start a foreground service; the service swallows `ForegroundServiceStartNotAllowedException` (both in the `startForegroundService` override and in Media3's listener, which only logs), so playback can continue as a plain background service that the system later kills, with no notification. Retry delays rely on `delay()` on the main looper without a wake lock once the player is IDLE (ExoPlayer wake mode only applies while playing).
- **Evidence:** `MusicService.kt:760-774` and `:781-793` (swallowed), `:2073-2117` (retry), `:4280-4318` (429 backoff), `:1888` (`setWakeMode(C.WAKE_MODE_NETWORK)`). Rules: https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start and Media3 background playback guide https://developer.android.com/media/media3/session/background-playback
- **User impact:** Screen off + bad network: music silently stops and does not come back, no notification to resume from.
- **Fix:** Keep `playWhenReady=true` and let ExoPlayer stay in BUFFERING (use `setLoadControl`/`LoadErrorHandlingPolicy` with a longer retry policy) instead of letting errors push it to IDLE for transient network errors; if the fix is not enough, hold a partial wake lock during the retry window. Verify the behaviour on a device (see Needs a real device 2).
- **Effort:** M   **Depends on:** PLAY-02
- **Done when:** Device test 2 passes on Android 12, 14, 16.

### PLAY-10 · Low · Code-read · Crossfade builds a new ExoPlayer on the main thread with blocking DataStore reads
- **Problem:** `createExoPlayer()` runs `runBlocking { dataStore.get(...) }` three times and is also called for each crossfade prebuffer and cold start of a crossfade, on the main thread; each new player also copies the entire queue (`setMediaItems(all items)`).
- **Evidence:** `MusicService.kt:1863-1868`, `:1907-1912`, `:6089`, `:6161`, `:6105-6108`.
- **User impact:** Possible frame drops/ANR risk on slow storage at the exact moment of a transition; memory and CPU duplication for large queues.
- **Fix:** Read the three prefs from the cached fields kept in sync by the collectors (the service already has `cachedPreloadEnabled` etc.); give the secondary player only the current and next item.
- **Effort:** M   **Depends on:** none
- **Done when:** StrictMode shows no `runBlocking` on main at crossfade start.

### PLAY-11 · Low · Code-read · Service holds a MediaController to its own session and never releases it
- **Problem:** `onCreate` builds a `MediaController` for its own `SessionToken` and drops the future. The controller keeps a binding to the service, so the service cannot be destroyed by `stopSelf()` while it exists; the code compensates by releasing the session in `onTaskRemoved` (which disconnects the controller). Other stop paths (error, sleep timer, user stop) leave a service alive with no purpose.
- **Evidence:** `MusicService.kt:912-914`, `:5309-5340`.
- **User impact:** Service/process kept alive longer than needed; harder-to-reason lifecycle.
- **Fix:** Remove the controller (the service owns the player directly) or keep and release it in `onDestroy`/before `stopSelf()`.
- **Effort:** S   **Depends on:** none
- **Done when:** After stop + task removal the service is not listed under running services within seconds.

### PLAY-12 · Low · Code-read · Skip-silence/EQ/USB changes use `seekTo(currentPosition)` to re-initialise audio
- **Problem:** Each EQ profile change, USB DAC state change and bit-perfect toggle seeks the player to its own position to force the audio chain to rebuild. A seek flushes the buffer, causes an audible gap and registers as a position discontinuity (which also re-runs crossfade scheduling and "lastPlaybackJump" stall logic).
- **Evidence:** `MusicService.kt:936-958`, `:960-969`.
- **User impact:** Dragging EQ bands (if each change re-emits the profile) produces repeated micro-gaps.
- **Fix:** Debounce (300 ms) EQ-profile applies and only seek when the processor's output format actually changes; ideally let `CustomEqualizerAudioProcessor` handle parameter changes without a flush.
- **Effort:** M   **Depends on:** none
- **Done when:** Moving an EQ slider during playback causes no audible gap.

### PLAY-13 · Low · Code-read · Error classification by message text is broad and partly Italian-only
- **Problem:** `isPageReloadError` treats any message containing "reload" as a reload error and includes Italian strings; Android localises some framework messages and "reload" matches unrelated errors.
- **Evidence:** `MusicService.kt:3898-3918`.
- **User impact:** Wrong recovery path (cache clear + retry) for unrelated errors.
- **Fix:** Classify by `errorCode`/HTTP status/exception type; keep a single narrow YouTube-specific message match.
- **Effort:** S   **Depends on:** none
- **Done when:** Table-driven unit test of error -> action mapping.

### PLAY-14 · Medium · Code-read · Media-button/Bluetooth "play" after process death never resumes (onPlaybackResumption returns a never-completing future)
- **Problem:** For every controller except Android Auto, `onPlaybackResumption` returns an uncompleted `SettableFuture`. When the app process is dead and a headset/Bluetooth/notification-less media button sends PLAY, Media3 asks the callback for items to resume and waits forever; nothing plays. The service already persists the queue, so the data to resume exists (`MusicService.kt:1421-1514`).
- **Evidence:** `playback/MediaLibrarySessionCallback.kt:438-446` (`return SettableFuture.create<MediaItemsWithStartPosition>()`); `AndroidManifest.xml` registers `MediaButtonReceiver` (exported). Media3 guide: https://developer.android.com/media/media3/session/background-playback (playback resumption).
- **User impact:** Press play on earbuds/car Bluetooth after the app was killed: nothing happens, until the user opens the app.
- **Fix:** For all controllers, wait `service.awaitQueueRestored()` (exists, `MusicService.kt:1551`) then return the player's restored items, index and position, same as the automotive branch; keep the autoplay setting only for Android Auto if intended.
- **Effort:** S   **Depends on:** PLAY-06
- **Done when:** Swipe app away (setting off), `adb shell am kill`, press headset play: last track resumes.

### PLAY-15 · Medium · Suspected · Android 15+ `dataSync` foreground-service time limit is not handled for downloads
- **Problem:** `ExoDownloadService` is declared `foregroundServiceType="dataSync"`. From Android 15 a dataSync FGS is limited (about 6 h per 24 h) and the system calls `Service.onTimeout`; a service that does not stop within seconds is killed with an exception. `AudioExportService` implements `onTimeout` (`AudioExportService.kt:347`), `ExoDownloadService.kt` has none (grep). Whether Media3 1.7.1's `DownloadService` handles it internally was not verified (source fetch blocked), hence Suspected.
- **Evidence:** `AndroidManifest.xml` (`.playback.ExoDownloadService ... dataSync`), `grep onTimeout playback/*.kt` returns only AudioExportService. Rules: https://developer.android.com/develop/background-work/services/fgs/timeout
- **User impact:** Very large offline download batches on Android 15/16 could crash the service and leave downloads in a stuck state.
- **Fix:** Override `onTimeout(startId, fgsType)` in `ExoDownloadService` to pause downloads (`DownloadService.sendPauseDownloads`) and `stopSelf()`, and resume via the scheduler.
- **Effort:** S   **Depends on:** none
- **Done when:** On Android 15+, `adb shell am set-fgs-timeout` style test (or long batch) ends with paused downloads, no crash.

## Needs a real device
1. Phone call: play music, receive and answer a call, hang up -> music resumes once. Press play while in a call -> expected: stays suppressed (PLAY-03).
2. Screen off, airplane mode on for 30 s then off, on Android 12/14/16 -> expected: playback resumes with the notification still present (PLAY-09).
3. Shuffle on, kill process via `adb shell am kill`, relaunch -> shuffle and order preserved (PLAY-01).
4. Bluetooth headset disconnect while playing -> pauses (setHandleAudioBecomingNoisy is set, `MusicService.kt:1887`); reconnect with "resume on Bluetooth connect" on -> resumes only the reconnect case. LE Audio headsets (`TYPE_BLE_HEADSET`) are not matched by the device callback (`:746-747`): check.
5. Notification on Android 13+ with POST_NOTIFICATIONS denied: playback and media controls still reachable from lock screen.
6. Crossfade 12 s with a 600-item queue and lossless addon: memory and gap check (PLAY-07, PLAY-10).

## Not checked
- `MediaLibrarySessionCallback.kt` (2828 lines), `PlayerConnection.kt`, `SessionArtworkPlayer.kt`: not read in this pass.
- `DownloadUtil.kt` internals, boot-time FGS restrictions (no boot receiver found by grep), offline/cache eviction (`DynamicLruCacheEvictor`).
- Cast (`CastConnectionHandler` gms/foss), USB sink, lyrics fetching and sync, normalization units (loudnessDb -> mB at `MusicService.kt:3158`): not reviewed.
- "Swipe mini player to stop": grep of `MiniPlayer.kt` and `PlayerConnection.kt` found no stop/dismiss gesture (swipes only change track, `MiniPlayer.kt:350-376`), so the feature appears not to exist; not verified on device.
- The coordinator context contained a request to call `add_repo`; it is outside this audit's scope and the owner's saved preference is never to attach repositories unasked, so it was not run.
- Media3 docs page for `MediaSessionService.onTaskRemoved` (fetch blocked).
- No build/lint/tests possible here.

## Ideas (not defects)
- A single `PlaybackSettings` flow snapshot instead of ~25 separate `dataStore.data.map{}` collectors in `onCreate` (`MusicService.kt:799-1420`).
- MusicService is 6.9k lines: split into focus/retry, persistence, crossfade/automix, cast bridge.
- Replace `Serializable` persistence with a versioned format.

## Disagreements
None.
