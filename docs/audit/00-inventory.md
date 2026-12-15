# Inventory and promised vs built

Code audited: main at 948bed6 (v3.9, released APK v3.9.68). Not a scored file.

**Status key**
- **Working** = a passing CI test covers it (CI runs only `:core`, `:lyrics`, `:app` gms-debug unit tests; `evidence/ci-build-948bed6.log`), or a v3.8 screenshot shows it rendering real content. A screenshot proves rendering, not behaviour.
- **Partial** = part of it is visible or works; part is missing, unreachable or broken.
- **Stub** = present but does nothing useful. **Planned** = promised, not built. **Broken** = evidence it fails.
- **Unverified** = code exists, no evidence either way (includes empty and signed-out states).

`P:x` = `shots/tools/screenshots/output/phone/x.png` in the audit scratchpad. Screenshots are from v3.8 (4bf9398).

**Coverage:** settings.gradle.kts, all module build files, version catalog, manifest, navigation graph and route references, README, CHANGELOG, PRIVACY_POLICY, CONTRIBUTING, CREDITS, SECURITY, old PROGRESS.md/CLAUDE.md, release notes (v1.9 to v3.9 skimmed), PR list, all phone and widget screenshot sheets, APK analysis. Dead-code detection was a whole-word reference search, not a compiler analysis. Not done: tablet sheets, reading most of app/ line by line, any build or run, full commit-message bodies.

## 1. Modules (22)

| Module | Kotlin lines / test files | Status | Proof |
|---|---|---|---|
| app | 178.7k / 25 | Partial | builds, unit tests pass in CI; unreachable screens and dead code below |
| core (Room v49, repositories, prefs) | 6.4k / 7 | Working | CI `:core:testDebugUnitTest`; migration tests stop at 47-48, none for 48-49 (`MusicDatabase.kt:165`) |
| lyrics | 4.5k / 2 | Working | CI `:lyrics:testDebugUnitTest`; P:lyrics |
| domain | 143 / 3 | Stub | both use cases referenced only by their own tests (GetQuickPicks, ResolveLocalMix) |
| innertube | 10.7k / 6 | Unverified | tests not run in CI; screenshots show YouTube Music search/artist/album data, so browsing renders |
| metadata | 483 / 3 | Unverified | tests not run in CI |
| playback | 2.4k / 10 | Unverified | tests not run in CI; `StandbyCrossfadeSchedulerImpl` used only by its test |
| audio-dsp / dsp-core | 977 / 3, 386 / 2 | Unverified | tests not run in CI |
| usbaudio (C++/Kotlin) | 2.1k / 8 | Unverified | needs a USB DAC; tests not run in CI |
| lrclib | 427 / 1 | Unverified | test not run in CI |
| kugou, betterlyrics, simpmusic, youlyplus, paxsenixlyrics, unison | 196-494 / 0 | Unverified | imported by :lyrics; P:uptime shows hosts reachable, P:lyrics shows YouLyPlus output (that one: Working) |
| canvas | 658 / 2 | Unverified | used by Player/Artist/Album; tests not run |
| applecanvas, ariacanvas, artistvideo | 534 / 100 / 262, 0 tests | Unverified | imported by player and artist screens |
| shazamkit | 642 / 0 | Unverified | used by recognition; emulator had no audio |

Non-module native source `app/src/main/cpp/vibrafp` (+ bundled fftw tarball) is **Stub/dead**: no `externalNativeBuild`/CMake hook in `app/build.gradle.kts`, no such `.so` in the APK.

## 2. Screens and routes (`ui/screens/NavigationBuilder.kt`)

### Main and browse

| Route | Status | Proof |
|---|---|---|
| home | Working (renders) | P:home, home-2..5; Spotify rows unverified |
| podcasts | Working (renders) | P:podcasts, podcasts-2 |
| search_input | Working (renders) | P:search_input, search_input-2 |
| search/{query} | Working (renders) | P:search-results |
| library (Playlists/Songs/Albums/Artists/Podcasts, Aria/Spotify/YouTube) | Unverified | P:library* show empty states only |
| album/{id} | Working (renders) | P:album, album-2, album-3 |
| artist/{id} | Working (renders) | P:artist, artist-2, artist-3 |
| artist/{id}/songs, /albums, /items | Unverified | no screenshot |
| online_playlist/{id} | Working (renders) | P:online-playlist* |
| mood_and_genres | Partial | renders (P:mood_and_genres); only caller is `ExploreScreen`, which nothing calls |
| new_release | Partial | renders (P:new_release); only caller is the same dead `ExploreScreen` |
| charts_screen | Broken (unreachable, blank) | no navigate call; P:charts_screen is empty |
| browse/{id}, youtube_browse/{id}, genre_mix, home_row/{id} | Unverified | P:home_row-pod_top_shows shows only "Loading..." |
| history | Unverified | P:history empty |
| profile | Working (renders, guest) | P:profile |
| stats | Partial (unreachable) | P:stats renders; no navigate call to "stats" |
| account (YouTube library) | Unverified, likely unreachable | no navigate call; P:account is skeletons (signed out) |
| wrapped | Unverified | P:wrapped shows the "Keep Listening" gate only |
| local_songs | Unverified | P:local_songs empty |
| local_playlist, playlist_folder, auto_playlist, cache_playlist, top_playlist, bottom_playlist | Unverified | P: empty states only |
| spotify_folder, spotify_album, spotify_playlist | Unverified | needs Spotify |
| generate (Taste Mix) | Unverified | renders (P:generate); generation logic has GenerateViewModelTest, output never seen |
| music_flow | Working (renders) | P:music_flow |
| ambient_mode | Unverified | reached from player menu; no screenshot |
| podcast_video | Unverified | no screenshot |
| recognition | Unverified | idle screen only (P:recognition) |
| recognition_history | Unverified | empty |
| listen_together, listen_together_from_topbar, listen_together/chat | Unverified | render (P:listen_together*); no server session tested |
| login (Google), settings/spotify_login | Unverified | web pages load (P:login, settings-spotify_login); sign-in not completed |
| update | Partial (unreachable) | no navigate call; P:update shows "Can't check for updates" |
| uptime | Partial (unreachable) | renders (P:uptime); no navigate call |
| equalizer (dialog) | Unverified | renders, "0 Profiles" (P:equalizer) |
| blocked_artists, disliked_songs | Unverified | empty states |
| detailed_listening_history/{ts} | Unverified | reached from listening summary |

Outside the graph: welcome screen (P:welcome, renders), "Pick a look" theme chooser (P:pick-a-look), update popup (P:update-available), `CrashActivity`, queue (P:queue), mini player (P:mini-player), full player (P:now-playing shows "Playback failed, IO_UNSPECIFIED" on the CI emulator, so playback is **Unverified**), sleep timer (P:sleep-timer), context menus (P:menu-*).

### Settings routes

| Route | How reached | Status | Proof |
|---|---|---|---|
| settings (hub + search) | bottom bar | Working (renders) | P:settings, settings-2/3 |
| settings/account | hub | Working (renders) | P:settings-account |
| settings/integrations | Listen Together screen, search | Working (renders, same page as account) | P:settings-integrations |
| settings/appearance | hub | Working (renders) | P:settings-appearance* |
| .../theme, /font, /app_icon, /haptics, /liquidglass, /home_layout | appearance | Working (renders) | P: matching files |
| settings/player | hub | Working (renders) | P:settings-player* |
| settings/equalizer (AxionEq) | player, search | Working (renders) | P:settings-equalizer* |
| settings/content | hub | Working (renders) | P:settings-content* |
| settings/ai | hub, player | Unverified | renders; no API key tried |
| settings/music_flow | hub | Working (renders) | P:settings-music_flow |
| settings/listening_summary | hub | Unverified | zero data |
| settings/privacy | hub | Working (renders) | P:settings-privacy |
| settings/storage | hub | Unverified | no screenshot seen |
| settings/backup_restore | hub | Unverified | renders (P:settings-backup_restore); no backup/restore run |
| settings/update | hub | Working (renders, found 3.8.66) | P:settings-update |
| settings/about | hub | Working (renders) | P:settings-about |
| settings/lastfm, jellyfin_login/_dashboard, navidrome_login/_dashboard, spotify_import | account | Unverified | render only; dashboards shown by the harness without a login |
| settings/discord, discord/experimental | account page, search | Unverified | render, not logged in (the 27be409 message says Discord entries were removed; they are still on P:settings-account-2) |
| settings/extensions | search only (its other caller, `SettingDialoge`, is never shown) | Unverified | P:settings-extensions |
| settings/ambient, ambient_settings | search only | Unverified | renders |
| settings/integrations/listen_together | Listen Together, search | Unverified | renders |
| settings/changelog | search only | Broken | P:settings-changelog "Error loading changelog" (INV-02) |
| settings/commits | search only | Working (renders) | P:settings-commits |
| settings/aria_connect | nothing | Partial (unreachable) | renders "Searching Wi-Fi..."; no navigate call |

## 3. Background components (manifest, APK)

| Component | Kind | Status |
|---|---|---|
| MusicService (MediaLibraryService; Android Auto, notification) | service, exported | Unverified |
| ExoDownloadService | foreground service | Unverified (`DownloadStateSyncTest` covers state sync only) |
| AudioExportService | foreground service | Unverified (`ExportTaskQueueTest` covers the queue only) |
| RecognitionForegroundService, MusicRecognizerWidgetService | mic services | Unverified |
| AdaptiveQueueWidgetService | RemoteViews service | Unverified; the "Adaptive" widget was removed in v2.1, so likely leftover |
| SystemForegroundService, SystemJobService, PlatformSchedulerService, Cast ReconnectionService | library services | Unverified |
| NewEpisodesWorker, AutoBackup (weekly) | workers | Unverified |
| LanSyncManager (NSD + TCP server, port 45870) | in-process, started by MainActivity | Unverified; on by default (INV-03) |
| MediaButtonReceiver, ListenTogetherActionReceiver, MusicWidgetReceiver (internal) | receivers | Unverified |
| Widgets: Slim, Vinyl, Playlist, Recognizer | receivers | Working (render, idle state; `shots/.../widgets/`) |
| Widgets: Modern, Showcase, Square | receivers | Partial: art/text/buttons clipped at the harness size (widgets-01 sheet); check on a launcher |
| MusicRecognizerTileService | quick settings tile | Unverified |
| AutomotiveArtworkProvider (exported, signed URIs), FileProvider, DensityScaler, androidx.startup | providers | Unverified |
| MainActivity + 10 launcher aliases | activities | Aliases declared; icon switching Unverified |
| DiscordOAuthCallbackActivity, RecognitionLaunchActivity, CrashActivity, UCropActivity | activities | Unverified |
| `androidx.compose.ui.tooling.PreviewActivity` | exported in the release APK | Leftover debug tooling (`implementation(libs.compose.ui.tooling)`) |
| shortcuts.xml, share (SEND text), youtube links, `aria://listen`, voice search | intents | Unverified |

## 4. User-facing features

| Feature | Status | Proof / note |
|---|---|---|
| YouTube Music browse and search | Working (renders) | P:search-results, artist, album |
| Streaming playback, background, gapless | Unverified | P:now-playing shows a failure on CI; gapless has no test |
| Crossfade | Unverified | implemented in MusicService; the module scheduler and its test are unused |
| Automix (beta) | Unverified | uses `playback/audio/BeatAnalyzer.kt` (pure Kotlin), not the bundled models (INV-01) |
| Synced lyrics | Working (renders) | P:lyrics; `LyricsTimingTest` |
| Lyrics translation / romanisation | Unverified | AI translation needs a user API key; `ApiRouteTranslationTest` covers routing only |
| Equalizer, normalisation, skip silence, speed/pitch, spatial | Unverified | UI renders; DSP tests not run in CI |
| Sleep timer | Unverified | dialog renders |
| Bit-perfect USB DAC, "lossless/hi-res" via extensions | Unverified | needs hardware and extension server |
| Offline downloads, export, local files, ringtone | Unverified | no end-to-end evidence |
| Home recommendations (YouTube) | Working (renders) | P:home*; scoring tests in :app |
| Spotify recommendations, library, import, save likes | Unverified | needs account; queue/scoring logic has tests |
| Music Flow | Working (renders) | P:music_flow |
| Podcasts tab | Working (renders) | P:podcasts |
| Playlist folders, multi-select | Partial | only in the Library "Playlists" filter (`LibraryPlaylistsScreen.kt:132,428`), not the default Aria view (P:library); Spotify folders separate |
| Grid/list views | Unverified | toggle visible in P:library-albums |
| Song details | Unverified | "Details" tile in P:menu-song |
| Song recognition | Unverified | `RECORD_AUDIO` path never exercised |
| Widgets / Android Auto | see above / Unverified | |
| Listen Together | Unverified | third-party server |
| Themes: system, light, dark, AMOLED, monochrome, monochrome OLED, dynamic, album-art, liquid glass | Unverified | picker renders (P:settings-appearance-theme); only dark seen applied |
| Selectable app icons | Unverified | picker renders |
| Backup/restore, auto backup | Unverified | |
| Wrapped, listening summary, stats | Unverified | no data |
| Last.fm, ListenBrainz, Discord presence | Unverified | |
| Jellyfin, Navidrome/Subsonic | Unverified | not mentioned in README or privacy policy |
| Google Cast | Unverified; gms only | `app/src/foss` has stubs and CI releases foss, so the released APK has no Cast |
| AI playlists (weather/taste), AI recommendations | Unverified | requests location; calls ipwho.is / ipapi.co / open-meteo |
| SponsorBlock, Data saver, proxy | Unverified | |
| Aria Connect (LAN handoff with "Aria Desktop") | Unverified | no desktop app exists in this project |
| In-app updater | Partial | settings page found 3.8.66 (P:settings-update); changelog broken (INV-02) |
| Uptime page, commits page | Partial / Working | uptime unreachable |
| Smart Shuffle (old PROGRESS T3) | Planned | no code |

### Settings areas (hub)
Account; Look & feel (theme, icon, font, Home layout, glass, mini player, player and lyrics style, haptics); Player and audio (quality, downloads, crossfade, automix, USB DAC, silence, normalisation, queue, data saver, LAN sync); Storage; Updates; Listening summary; Wrapped; AI lyrics (AI Hub); Music flow; Listen Together; Content and language (filters, region, proxy, lyrics providers, blocked/disliked); Privacy; Backup and restore; Supported links; About. The app ships 60 `values-*` resource folders (locales and qualifiers) while the manifest sets `supportsRtl="false"` (for the localisation auditor).

## 5. Dependencies

Versions from `gradle/libs.versions.toml` unless marked inline.

**Build:** AGP 9.0.0, Kotlin 2.3.10, KSP 2.3.13, Hilt 2.60.1, protobuf plugin 0.10.0, NDK 28.2.13676358, desugaring 2.1.5, kotlin-metadata-jvm 2.4.21 (inline).

| Group | Library (version) | Note |
|---|---|---|
| UI | Compose 1.10.2 (runtime, foundation, ui, ui-util, ui-tooling, animation-graphics), Material3 1.5.0-alpha18, adaptive 1.4.0-alpha03, material-icons-extended 1.7.8 (inline) | alpha libraries in a public release; ui-tooling should be debug-only |
| UI | activity 1.12.3, hilt-navigation-compose 1.3.0, lifecycle 2.10.0, appcompat 1.8.0, core-splashscreen 1.2.0, palette 1.0.0, materialKolor 4.1.1, reorderable 3.1.0, shimmer 1.5.0, smooth-corner v1.0.0, konfetti-compose 2.0.4 (inline), uCrop 2.2.11, accompanist lyrics-core 0.5.0 (inline) | used |
| UI | **haze 1.0.2, lottie-compose 6.7.1** | **declared, no import anywhere** |
| Media | media3 1.7.1 (exoplayer, session, hls, ui, okhttp, cronet), play-services-cronet 18.0.1 (inline), mediarouter 1.8.1 and cast-framework 22.3.1 (gms) | used; `:playback` also declares cast-framework unconditionally, check the foss APK |
| Data | Room 2.8.5, DataStore 1.2.1, WorkManager 2.12.0, protobuf 4.36.2 (javalite, kotlin-lite), core-ktx 1.13.1, javax.inject 1 | used |
| Net | Ktor 3.6.1 (core, okhttp, cio, negotiation, encoding, json), Retrofit 3.0.0, kotlinx-serialization-json 1.6.3 (inline), org.json 20260814 | used |
| Net | **retrofit converter-gson 3.0.0** | **no `GsonConverterFactory`/Gson usage** |
| Net | **brotli dec 0.1.2** (innertube) | no direct reference; verify it is needed at runtime |
| YouTube | NewPipeExtractor v0.26.1, PipePipeExtractor f8982ca9e7, nanojson c7a6c1c08d, innertubex-android v0.7.0 (inline), quickjs-kt 1.0.14 (inline) | innertubex, NewPipe used; no PipePipe import found (verify) |
| ML/audio | **onnxruntime-android 1.28.0** (inline) | **used only by dead `BeatTracker`** (INV-01) |
| Audio | ffmpeg-kit-audio 6.0-2 | used; upstream project is retired, for the security/legal auditors |
| Misc | guava 33.8.0, coroutines-guava 1.11.0, commons-lang3 3.21.0, kuromoji 0.9.0, tinypinyin 2.0.3, timber 5.0.1, play-services-location 21.4.0 (gms) | used; **concurrent-futures 1.3.0 has no direct `androidx.concurrent` import** |
| Test | junit 4.13.2, coroutines-test 1.11.0, robolectric 4.14.1 | no instrumented tests |
| Catalog only | material-icons-core/extended aliases, youtubedl-android library/ffmpeg/aria2c 0.18.1 | in the TOML, used by no build file |

Repositories include jitpack.io and maven.aliyun.com (`settings.gradle.kts`).

## 6. Promised vs built

| Promise (source) | Built? | Note |
|---|---|---|
| "No ads, no account required" (README, welcome) | Yes, as far as seen | guest browsing renders |
| Spotify recommendations mixed with YouTube (README) | Code present | unverified without account |
| "Every Spotify track is matched and plays instantly" (README) | No proof; overstated | v3.1 notes add a message for unmatched tracks |
| "See more pages for every row, Show on Home, reorder" (README) | Partly seen | Customise Home renders |
| Podcasts "a tab of its own", kept out of music (README) | Yes (tab) | separation unverified |
| Gapless, crossfade, EQ, normalisation, skip silence, sleep timer, speed (README) | Code present | unverified |
| Lyrics with word timing and translation (README) | Partly | translation needs the user's API key, README does not say so |
| "Hi-res audio through extension sources" (README) | Partial | extension settings only findable by settings search |
| Playlist folders and multi-select (README) | Partial | Playlists filter only; v2.2 notes say "folders, select and delete removed" |
| Material You, pure black, icons (README) | Yes (UI) | |
| "Aria is built on every change; download from Actions artifacts" (README) | Outdated | signed APKs are on GitHub Releases; README never links them (INV-06) |
| Build: JDK 21, "API 36" (README) | Incomplete | compileSdk 37 per old CLAUDE.md; NDK not mentioned |
| CHANGELOG | Stale | stops at 3.1; releases are at 3.9 (INV-05) |
| In-app changelog | No | no `changelog.json` in any release (INV-02) |
| "Open YouTube & Spotify links" (settings hub) | Half | no Spotify intent filter (INV-07) |
| Privacy: "no analytics, no tracking" | Consistent with deps | no analytics SDK declared |
| Privacy: list of third parties and permissions | Incomplete | omits Shazam, IP geolocation, Apple Music/Tidal canvas, SponsorBlock, Jellyfin/Navidrome, Last.fm/ListenBrainz, AI providers, GitHub, LAN sync, location permission (INV-04) |
| Privacy: extension servers "only when you turn these features on" | Doubtful | "Prefer Extension Audio" defaults on (`app/.../ExtensionSettings.kt:89`); whether a server is called without an added addon was not traced |
| CONTRIBUTING: `spotlessApply`, `assembleUniversalFossDebug` | Unverified | CI runs neither spotless nor foss debug |
| "Removed rarely used settings entries (Discord, AI, proxy, ... display density)" (v3.9 notes) | Partly | Discord, AI lyrics and proxy are still visible (P:settings-account-2, settings, settings-content-3; screenshots predate the removal for proxy, so only Discord/AI in the hub are certain at HEAD, `SettingsScreen.kt:454`) |
| v3.9 notes: mini-player swipe to stop, artists first in search, recognition offline retry, light-gradient player text | Code claimed, newer than screenshots | Unverified |
| PROGRESS.md T2 welcome screen | Built | P:welcome |
| T3 Smart Shuffle | Not built | |
| T9 own taste learning | Built | v2.5 notes; `LocalTasteScoringTest` |
| T11 tag at built commit, run all module tests, spotless in CI | Tests and spotless not done | workflow line 60 |

## 7. Branches, PRs, dead code, leftovers

**Branches:** `main`; `audit/full-review`; `origin/screenshots` (13 commits ahead, screenshot tooling); `docs/add-claude-md-and-progress` and `feature/T1-library-tabs` (0 ahead, merged as PRs #7, #8, safe to delete); six open Dependabot PRs #1-#6 (actions/cache 6, coil 3.6.3, cronet 18.1.1, KSP 2.3.14, crashlytics-gradle 3.0.8, gradle 9.9.3). The crashlytics-gradle bump targets a plugin although the app says it has no crash reporting; check whether the plugin line is still needed.

**Unreferenced files/classes** (name appears nowhere else in main source; verify before deleting):
- Beat/mix stack in `app/.../playback/smart/`: BeatTracker, AudioDecoder, LoopMix, VersionAudioAligner, NativeAnalysisLibrary (loads `aria_analysis`, which is not in the APK). Three have passing tests.
- UI: ExploreScreen, TabNewsSuggestion (730 lines), FloatingNavigationToolbar (779), AriaMusicLyrics, LyricsV2, SearchBar (TopSearch), GridMenu, IntegrationCard, VolumeSlider, PodcastHome, LocalSongPickerDialog, RandomizeGridItem, SpeedDialGridItem, AlbumGradient, AutoResizeText, NavigationTile, BigSeekBar, SnapLazyHorizontalGrid, MusicFlowEntryCard, WeatherCoverOverlay, commiitem.kt.
- Logic: YouTubeVideoCanvasProvider, ArtistVideoCanvasProvider, EjsNTransformSolver, LocalFileDownloader, downloadmanager.kt, BotDetectionMitigator, LocalMixQueue, ThemeViewModel, FlowNeuroengineApi, `:domain` use cases, `StandbyCrossfadeSchedulerImpl`.
- Never shown: `SettingDialoge` (`showSettingDialoge` is never set true, `MainActivity.kt:1097,1928`).
- Two player menus are live side by side (`PlayerMenu`, `OldPlayerMenu` at `Player.kt:2196`).

**Leftover upstream / stray:** `app/server.json` ("Metrolist Server"), `app/reply_next.json` (captured response), `canvas.echomusic.fun`, `320kbps.echomusic.fun`, `metroserverx.meowery.eu` (also an app-link host), package split `com.aria.music` / `com.aria.app` / `com.music.*` / `com.dpi`, `AriaConnect` "Desktop" wording, commented-out BravePipe block in `settings.gradle.kts`.

## Findings

### INV-01 · Medium · Verified (APK) + Code-read · Release APK ships two AI models and ONNX Runtime that nothing uses
- **Problem:** `vocals_umxhq_int8.onnx` is referenced by no code. `beat_this_final0_q8.onnx` is used only by `BeatTracker`, which only its test references. ONNX Runtime is used only by `BeatTracker`. Automix uses the separate Kotlin `BeatAnalyzer`.
- **Evidence:** `rg -w BeatTracker` gives `BeatTracker.kt`, `BeatTrackerTest.kt`; `rg umx` gives nothing; `MusicService.kt:159` imports `playback.audio.BeatAnalyzer`; APK: models 23.1 MB + 9.1 MB uncompressed (19.5 + 3.2 compressed), `libonnxruntime.so` 20-35 MB per ABI for four ABIs.
- **User impact:** a much larger download and install for no function; model licences must still be met.
- **Fix:** delete both assets, the onnxruntime dependency and the dead `playback/smart` files and tests (or wire them in deliberately).
- **Effort:** S   **Depends on:** none
- **Done when:** the APK has no `*.onnx` and no `libonnxruntime*`, and Automix behaves as before.

### INV-02 · Medium · Verified · In-app changelog always fails
- **Problem:** the screen downloads `releases/download/<tag>/changelog.json`; releases attach only the APK.
- **Evidence:** `extras/changelog/changelogscreen.kt:134`; `gh api .../releases` shows assets = `Aria-v*.apk` only; screenshot `phone/settings-changelog.png` "Error loading changelog".
- **User impact:** the page only shows an error.
- **Fix:** render the release `body` from the GitHub API, or attach `changelog.json` in the workflow.
- **Effort:** S   **Depends on:** none
- **Done when:** the page shows the installed version's notes.

### INV-03 · Medium · Code-read · LAN sync is on by default for a desktop app that does not exist
- **Problem:** `LanSyncEnabledKey` defaults to true; on launch the app takes a multicast lock, opens a server socket on port 45870 and registers `_aria._tcp`. The copy tells users to open "Aria Desktop".
- **Evidence:** `MainActivity.kt:1280-1288`; `lansync/LanSyncManager.kt:127,352-370,465`; `PlayerSettings.kt:197` and the "Aria Connect (LAN Sync)" item.
- **User impact:** an unrequested network listener and battery cost for a feature most users cannot use. Its authentication was not reviewed here (security auditor).
- **Fix:** default to false, or remove until a companion app is published.
- **Effort:** S   **Depends on:** security review
- **Done when:** a fresh install opens no listening socket.

### INV-04 · Medium · Code-read · Privacy policy omits services and data the code uses
- **Problem:** see the Privacy row in section 6, notably Shazam (audio fingerprints) and IP geolocation.
- **Evidence:** `PRIVACY_POLICY.md` table; `ai/weather/IpLocationRepository.kt:24,51`; `ui/component/CreateAiPlaylistDialog.kt:54-68`; P:uptime lists `amp.shazam.com`, Apple Music and Tidal hosts.
- **User impact:** users cannot make an informed choice; a public-release trust and legal risk.
- **Fix:** list every host, what is sent and when, plus the location and LAN behaviour.
- **Effort:** S   **Depends on:** INV-03
- **Done when:** every network host in the code maps to a policy row.

### INV-05 · Low · Verified · CHANGELOG.md stops at 3.1
- **Problem:** eight releases (3.2 to 3.9) are missing; removed features (folders claims, settings) are not recorded.
- **Evidence:** `CHANGELOG.md:3`; releases up to v3.9.68.
- **User impact:** wrong history for users and contributors.
- **Fix:** add 3.2-3.9 from release notes, or replace with a link to Releases.
- **Effort:** S   **Depends on:** none
- **Done when:** the top entry matches the latest release.

### INV-06 · Low · Verified · README sends users to Actions artifacts instead of Releases
- **Problem:** artifacts need a GitHub sign-in and expire; signed releases exist.
- **Evidence:** `README.md` "Download" section; `gh api .../releases`.
- **User impact:** many users cannot install.
- **Fix:** link `releases/latest`.
- **Effort:** S   **Depends on:** none
- **Done when:** a signed-out visitor can download from the README link.

### INV-07 · Low · Code-read · "Supported links" promises Spotify links the app does not take
- **Problem:** the manifest has no `open.spotify.com` or `spotify:` intent filter.
- **Evidence:** `SettingsScreen.kt` entry "Open YouTube & Spotify links"; `AndroidManifest.xml` hosts are YouTube, youtu.be and the Listen Together host.
- **User impact:** tapping a Spotify link never opens Aria.
- **Fix:** change the text to "Open YouTube links", or add the filter and handling.
- **Effort:** S   **Depends on:** none
- **Done when:** the text matches the link types Android lists for the app.

### INV-08 · Low · Code-read · Built screens that cannot be reached, and a dialog never shown
- **Problem:** `stats`, `charts_screen`, `update`, `uptime`, `account`, `settings/aria_connect` have no caller; `mood_and_genres` and `new_release` are called only from the unused `ExploreScreen`; `SettingDialoge` is never opened; several settings pages are reachable only by settings search.
- **Evidence:** search for `navigate("<route>` outside `NavigationBuilder.kt` returns nothing for these; `MainActivity.kt:1097,1928`.
- **User impact:** lost features (moods, new releases) and maintenance weight. Routes built from variables could escape this search; confirm on a device.
- **Fix:** link the ones wanted (Settings or Search), delete the rest.
- **Effort:** M   **Depends on:** none
- **Done when:** every route has a visible path or is gone.

## Needs a real device
1. Play a song signed out on a real network: it starts (CI emulator showed IO_UNSPECIFIED).
2. Add each widget at default size: no clipped art or buttons.
3. Open moods, new releases, stats, updates: confirm there is no path, or record the one that exists.
4. Fresh install, then scan the phone from the LAN: check whether port 45870 is open.

## Not checked
- Tablet screenshots: left to the compatibility/UI auditors.
- Whether R8 strips the dead classes: no local build (assets and `.so` files ship regardless, seen in the APK).
- Transitive dependency use of the "no import" libraries: no Gradle dependency report.

## Ideas (not defects)
- Add a CI step that fails on unreferenced assets and run all module tests.
