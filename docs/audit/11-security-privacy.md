# Security and privacy (OWASP MASVS v2)

**Score: 38/100** – The sign-in WebViews, the PKCE Discord flow and the signed artwork provider are handled with care. But the LAN sync server is on by default, listens on all interfaces, has no authentication on any data route, and hands the user's YouTube cookie to any device on the same Wi-Fi (SEC-01). Tokens are stored in plaintext, the manual backup includes them by default, cleartext HTTP is allowed app-wide, and the privacy policy omits location, AI providers and several services the code really calls. To reach 100: fix SEC-01/02 (or ship LAN sync off and authenticated), encrypt or exclude tokens from backups, tighten network and WebView settings, make the policy match the code, and replace ffmpeg-kit.

**Coverage:** Read in full or in the relevant part: `AndroidManifest.xml` (main, foss, gms), `network_security_config.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, `app/build.gradle.kts`, `.github/workflows/android-build.yml`, `LoginScreen.kt`, `SpotifyLoginScreen.kt`, `DiscordTokenWebView.kt`, `SpotifyAuth.kt`, `WebAuthSessionCleaner.kt`, `LanSyncManager.kt` (server `start()`, request handler, pairing, sync bundle build/apply), `AutomotiveArtworkProvider.kt`, `AutomotiveArtwork.kt`, `MediaLibrarySessionCallback.onConnect`, `MusicWidgetReceiver.kt`, `MusicService.onStartCommand`, `DiscordOAuthCallbackActivity.kt`, `ListenTogetherServers.kt`, WebView settings in `CipherWebView.kt`/`EjsNTransformSolver.kt`/`PoTokenWebView.kt`, `BackupRestoreViewModel.backup`, `AutoBackup.kt`, `NavidromeRepository.kt`, `PreferenceKeys.kt` keys, updater file list. Git history: file-add scan over all 70 commits for key/keystore/env files, and regex scan for common token formats (AWS, Google, GitHub, OpenAI style) in history and tree. Hosts: grep of every URL host in `*.kt`. APK facts come from `evidence/apk-analysis.txt`.
Not read: see "Not checked". No device, so nothing here is Verified by running; "Verified" is used only for APK/manifest facts and the regex check.

## Findings

### SEC-01 · Critical · Code-read · LAN sync hands the YouTube cookie to anyone on the network, no authentication
- **Problem:** `LanSyncManager.start()` opens `ServerSocket(45870)` on all interfaces and serves plain HTTP. The handler `handleHttpClient` routes `/v1/sync`, `/v1/state`, `/v1/control`, `/v1/handoff`, `/v1/episodes/sync` with no check of the paired device, the pair token, or any header. `/v1/sync` replies with `buildLocalSyncBundle()`, which includes `googleAccount.cookie` (the full YouTube/Google session cookie `InnerTubeCookieKey`), account name and email, all local playlists and the Spotify playlists. The `pairToken` is generated (`handlePairVerify`) and stored, but `KEY_PAIR_TOKEN` is never read by the server side (grep: only lines 132, 1300, 1338, 1364, 1371). The same route also accepts an incoming bundle and writes a cookie into DataStore when the user has none (`applyIncomingSyncBundle`).
- **Evidence:** `app/src/main/kotlin/com/aria/music/lansync/LanSyncManager.kt:368` `ServerSocket(45870)`; `:377` `ss.accept()`; `:803-922` handler (no auth); `:900-904` `"/v1/sync"` returns `buildLocalSyncBundle().toString()`; `:1401-1415` cookie put into the bundle; `:1552-1560` unauthenticated write. Default on: `MainActivity.kt:1281` `defaultValue = true`, `:1287-1288` `if (lanSyncEnabled) lanSyncManager.start()`.
  Attack: `curl -X POST http://<phone-ip>:45870/v1/sync -d '{}'` from any device on the same Wi-Fi (public Wi-Fi, hostel, university network). Not run here (no device).
- **User impact:** account takeover of the user's Google/YouTube account session by anyone on the same network, with no user action, for every user who is signed in and has not turned the setting off.
- **Fix:** (1) Default `LanSyncEnabledKey` to false in `MainActivity.kt:1281`, `PlayerSettings.kt:197`, `AudioDeviceBottomSheet.kt:1490`. (2) In `handleHttpClient`, reject every route except `/v1/pair/start` and `/v1/pair/verify` unless the request carries `Authorization: Bearer <pairToken>` equal (constant-time) to the stored token. (3) Remove `googleAccount.cookie` from the bundle, or send it only over an authenticated, encrypted channel after an explicit confirmation on the phone. (4) Bind to the Wi-Fi interface address, not the wildcard.
- **Effort:** M   **Depends on:** none
- **Done when:** a fresh install opens no listening socket; with sync on, an unpaired `curl` to every `/v1/*` route except pairing returns 401; no response body ever contains `cookie`.

### SEC-02 · High · Code-read · Same server: unauthenticated remote control, queue injection, pairing brute force
- **Problem:** `/v1/control` (play, pause, next, volume, play_index) and `/v1/handoff` (replaces the whole queue with items supplied by the caller, `playQueue(...)`) work for any caller. `/v1/pair/start` lets any host pop a pairing dialog and sets the "peer" host from the request body. `/v1/pair/verify` checks a 6-digit code with no attempt limit and no lockout, over cleartext HTTP, so the code is sniffable or brute-forceable within its 60 s window (about 1M tries; the server accepts unlimited local connections).
- **Evidence:** `LanSyncManager.kt:850-871` control/handoff routes; `:985-1036` `applyLocalControl`; `:1038-1071` `applyLocalHandoff`; `:872-889` pair/start; `:1347-1357` code compare with no counter.
- **User impact:** a neighbour on the same network can pause or skip your music, replace your queue, change volume, and spam pairing prompts; with a brute-forced code they obtain the pair token.
- **Fix:** as SEC-01 step 2; add a failed-attempt counter in `handlePairVerify` (3 tries, then invalidate the session); rate limit `/v1/pair/start` (one pending request); use HTTPS with a pinned self-signed key exchanged at pairing, or at least HMAC each request with the pair token.
- **Effort:** M   **Depends on:** SEC-01
- **Done when:** unauthenticated `/v1/control` and `/v1/handoff` return 401; a fourth wrong pairing code returns an error even if the fifth is correct.

### SEC-03 · Medium · Code-read · Manual backup includes every token by default; policy and code comment say the opposite
- **Problem:** `BackupIncludeSettingsKey != false` means the settings file is included unless the user turned it off. That file is the whole DataStore: YouTube cookie, Spotify `sp_dc` and access token, Discord token and refresh token, Last.fm session, ListenBrainz token, Listen Together session token, proxy password, OpenRouter/DeepL keys. The zip is written unencrypted to a user-chosen location that may be a cloud-synced folder. `AutoBackup.kt:24` says "Logins and settings are deliberately not included" while the same file includes the settings file when the toggle is on. Restore also writes the file straight back (`BackupRestoreViewModel.kt:99-101`).
- **Evidence:** `viewmodels/BackupRestoreViewModel.kt:59-65`; `utils/AutoBackup.kt:23-24,58-63`; keys in `core/.../constants/PreferenceKeys.kt:14,18,125,233,239,277,278,522,533,581,832`.
- **User impact:** a backup file shared for support or synced to a cloud drive gives away account access.
- **Fix:** write a filtered copy of the preferences: drop all keys on the list above before zipping (`Preferences.toMutablePreferences().remove(...)`), and say so in the UI. Default to "no" for including settings.
- **Effort:** S   **Depends on:** none
- **Done when:** a backup zip opened with a hex viewer contains none of the cookie/token values after signing in to every service.

### SEC-04 · Medium · Code-read · Credentials stored in plaintext (DataStore, SharedPreferences), including a Navidrome password
- **Problem:** No use of Keystore, EncryptedSharedPreferences or an equivalent anywhere (grep `AndroidKeyStore|EncryptedSharedPreferences|MasterKey|Cipher.getInstance` returned nothing in app code). Navidrome keeps the server password itself in `navidrome_prefs` (`KEY_PASSWORD`); Jellyfin keeps the access token in prefs; all cookies and tokens above sit in `datastore/settings.preferences_pb`. MASVS-STORAGE-1.
- **Evidence:** `app/cloud/NavidromeRepository.kt:35,64,96`; `JellyfinRepository.kt:35,87`; `PreferenceKeys.kt` (list above). `AndroidManifest.xml` has `allowBackup="true"`.
- **User impact:** on a rooted device, or from any ADB/`run-as` or backup extraction, all accounts are readable. Navidrome password is reusable beyond Aria.
- **Fix:** wrap secret values with an AES-GCM key held in the Android Keystore before writing to DataStore/prefs (a small `SecretStore` used by those keys). For Navidrome, store the Subsonic salt+token pair instead of the password where the server supports it.
- **Effort:** M   **Depends on:** none
- **Done when:** `grep` of the pb/xml files after sign-in finds no readable cookie or password.

### SEC-05 · Medium · Code-read · Cleartext HTTP is allowed for every host; Subsonic and Jellyfin send secrets in URLs
- **Problem:** `network_security_config.xml` sets `base-config cleartextTrafficPermitted="true"` (comment says it is for Listen Together local servers, but Listen Together uses `wss://`). Any http URL the user enters for Jellyfin/Navidrome is allowed (`NavidromeScreens.kt:137` even offers an "Add http://" button). Jellyfin appends `api_key=<token>` to URLs (`JellyfinApiService.kt:287,296`), and Navidrome falls back to password auth when the server answers code 41 (`NavidromeApiService.kt:170-176`).
- **Evidence:** `res/xml/network_security_config.xml:5`; files above.
- **User impact:** on public Wi-Fi a user who types an http server address leaks the media server credentials; any accidental http call elsewhere is not blocked either.
- **Fix:** set `cleartextTrafficPermitted="false"` in base-config; allow only RFC1918/loopback by app logic (check host before building the request; Android has no CIDR support in the config) and show a warning dialog for non-LAN http. The LAN sync port needs the same check.
- **Effort:** M   **Depends on:** none
- **Done when:** a request to `http://example.com` from the app fails with a cleartext error; an `http://192.168.x.x` Navidrome server still works after a visible warning.

### SEC-06 · Medium · Code-read · Discord user token is scraped from discord.com localStorage; the WebView has no URL limits; undisclosed
- **Problem:** `DiscordTokenWebView` loads the full discord.com login, spoofs a Windows Chrome user agent, runs JS to bypass the page's localStorage protection and reads `token`, then stores it (`DiscordTokenKey`). A Discord user token gives full account control and automating with it is against Discord's terms (account ban risk for the user). Nothing limits navigation to discord.com. The policy only says "Discord: show what you're listening to".
- **Evidence:** `ui/screens/settings/DiscordTokenWebView.kt:25-31,36-48,53-70,77`; `DiscordSettings.kt:690`; `PreferenceKeys.kt:277`. An OAuth+PKCE path also exists (`discord/DiscordOAuthRepository.kt:78-124`, state checked) and is the safer route.
- **User impact:** account-takeover value token held in plaintext; possible Discord account suspension.
- **Fix:** remove the token-scrape login (keep OAuth); if kept, restrict `shouldOverrideUrlLoading` to `discord.com`, add a clear warning dialog, and list it in the policy.
- **Effort:** S   **Depends on:** SEC-04
- **Done when:** no code path reads localStorage `token`, or the user must accept a risk dialog first.

### SEC-07 · Medium · Verified (regex) / Code-read · Login WebView host allow-list matches attacker domains
- **Problem:** `ALLOWED_LOGIN_HOSTS_REGEX = (^|\.)(google|youtube|...)\.[a-z.]+$`. The part after `google\.` accepts any further labels, so `google.evil.com`, `youtube.attacker.org` and `www.youtube.com.evil.net` all pass (run with Python `re`: True for all three, False for `evil.com`). Pages in the allowed set stay inside the WebView, which has `javaScriptEnabled`, a JS interface named `Android` and a mobile-spoofed user agent. The same screen ends login by reading the whole cookie jar.
- **Evidence:** `ui/screens/LoginScreen.kt:55-64,186-212,286-327`.
- **User impact:** a crafted link or redirect on a Google page could keep the user on an attacker page inside the sign-in screen (credential phishing inside a trusted-looking window). Needs a navigation to be triggered from inside the sign-in flow, so reach is limited.
- **Fix:** anchor and enumerate: `^([a-z0-9-]+\.)*(google\.com|youtube\.com|gstatic\.com|googleusercontent\.com|googleapis\.com|googlevideo\.com)$|^g\.co$`; Google ccTLD sign-in domains can be listed explicitly. Also drop the `Android` JS interface after the two values are captured.
- **Effort:** S   **Depends on:** none
- **Done when:** unit test: `google.evil.com` and `www.youtube.com.evil.net` are rejected, `accounts.google.com` and `music.youtube.com` accepted.

### SEC-08 · Medium · Code-read · Updater cannot install in the shipped FOSS APK, and no checksum is checked
- **Problem:** The FOSS manifest removes `REQUEST_INSTALL_PACKAGES` (`app/src/foss/AndroidManifest.xml:3`), and the CI builds `assembleUniversalFossRelease`. The released APK permission list has no `REQUEST_INSTALL_PACKAGES` (`apk-analysis.txt`). The updater still calls `canRequestPackageInstalls()` (`ariaupdater.kt:326`) and opens the APK with `ACTION_VIEW`; without the permission declared, Android 8+ will not let the user grant "install unknown apps", so the in-app update flow cannot complete. Separately, the release workflow publishes no SHA-256 and the updater verifies none; integrity relies on Android's same-signer check only (adequate against tampering with the APK, but there is no early failure and no defence for a leaked key).
- **Evidence:** as above; download URL source `ariaupdater.kt:685,751-756` (HTTPS GitHub API).
- **User impact:** users are sent to a dead end when they tap "Update"; security fixes (like SEC-01) cannot reach them in-app.
- **Fix:** keep the permission in the release flavour used on GitHub (remove the `tools:node="remove"` for the GitHub build, keep it only for F-Droid), and publish `Aria-vX.sha256` as a release asset that the updater checks before launching the installer.
- **Effort:** S   **Depends on:** none
- **Done when:** on a device with the release APK, "Update" shows the "allow from this source" prompt and installs; a modified APK is rejected by the hash check.

### SEC-09 · Medium · Code-read · Privacy policy does not match what the app sends
- **Problem:** The policy lists YouTube, Spotify, lyrics providers, "optional extension and Listen Together servers" and Discord. The code also contacts, among others: open-meteo.com (weather, with the user's precise latitude/longitude), ipwho.is and ipapi.co (IP geolocation), AI providers chosen by the user (openrouter.ai, api.openai.com, api.anthropic.com, api.mistral.ai, api.groq.com, api.x.ai, generativelanguage.googleapis.com, api.perplexity.ai and others), DeepL, Last.fm/ListenBrainz (scrobbles), Shazam (`amp.shazam.com`, audio fingerprints from the microphone), Jellyfin/Navidrome servers, Apple Music, Tidal, SponsorBlock (`sponsor.ajay.app`), Wikipedia, and `api.github.com` (update check, Spotify TOTP secret gist). The Listen Together default server `metroserverx.meowery.eu` is run by a third party and its list comes from `server.json` in this repo. The policy's "Permissions" section does not mention location (`ACCESS_FINE_LOCATION` is in the APK) and says nothing about the Navidrome/Jellyfin/Discord/Last.fm credentials stored. "Sign-in cookies for YouTube Music and Spotify" is incomplete.
- **Evidence:** `PRIVACY_POLICY.md:14-22`; host list from grep of `*.kt`; `ai/weather/WeatherRepository.kt:16`; `ai/weather/IpLocationRepository.kt:24`; `listentogether/ListenTogetherServers.kt:21-55`; `AndroidManifest.xml:11-12`; `evidence/apk-analysis.txt` permission list.
- **User impact:** users cannot learn where their location, listening history or microphone-derived data goes; GitHub distribution with a wrong policy is a reputational and legal exposure.
- **Fix:** add rows for each service above with "what is sent", add location and microphone to Permissions with purpose, list every credential stored locally, and state that the AI features send prompts and listening context to the provider the user configures. Cross-ref INV-04.
- **Effort:** S   **Depends on:** none
- **Done when:** every host in the code grep has a policy row.

### SEC-10 · Medium · Code-read · ffmpeg-kit 6.0-2 is a retired, unpatched dependency
- **Problem:** `libs.ffmpeg.kit.audio` = `com.arthenica:ffmpeg-kit-audio:6.0-2` (FFmpeg 6.0 era, native code parsing downloaded media). The project README states "FFmpegKit has been officially retired" (July 2026 update), so no security fixes will come.
- **Evidence:** `gradle/libs.versions.toml:47,148`; `app/build.gradle.kts` `implementation(libs.ffmpeg.kit.audio)`; https://raw.githubusercontent.com/arthenica/ffmpeg-kit/main/README.md. I did not enumerate individual FFmpeg CVEs against this build.
- **User impact:** memory-safety bugs in demuxers and decoders stay open for a feature that processes untrusted network files.
- **Fix:** move to a maintained fork or Media3 Transformer for the export path; until then limit it to files Aria itself downloaded.
- **Effort:** L   **Depends on:** none
- **Done when:** the dependency is replaced, or a documented decision keeps it with the input restriction.

### SEC-11 · Medium · Code-read · Solver WebViews run remote JavaScript with file access enabled
- **Problem:** `CipherWebView` and `EjsNTransformSolver` execute YouTube player JavaScript (downloaded at runtime) with `allowFileAccess = true`, `allowFileAccessFromFileURLs = true` and a `file://<cacheDir>/` base URL; `blockNetworkLoads = true` limits exfiltration but the page can read file:// URLs, and a JS interface (`CipherBridge`/`EjsBridge`) is exposed. A compromised or hostile script could read cache files and pass them to the bridge or to values the app later sends out.
- **Evidence:** `utils/cipher/CipherWebView.kt:105-111,197-198`; `utils/sabr/EjsNTransformSolver.kt:117-123,224-225`. PoToken WebView uses `loadDataWithBaseURL("https://www.youtube.com", ...)` (`PoTokenWebView.kt:98`), which is the normal pattern.
- **User impact:** low probability, but the code runs third-party scripts; the safe settings cost nothing.
- **Fix:** set `allowFileAccess = false`, `allowFileAccessFromFileURLs = false`, `allowUniversalAccessFromFileURLs = false`; load the script with a `https://www.youtube.com` base URL as the PoToken one does.
- **Effort:** S   **Depends on:** none
- **Done when:** cipher and n-transform still resolve streams on a device with the settings off.

### SEC-12 · Low · Code-read · Third-party Last.fm key and secret are hard-coded and in history; comment says "GitHub Secrets"
- **Problem:** `lastFmKey`/`lastFmSecret` are string literals; the comment above claims they come from secrets. They are in the first commit `d652916` (2026-12-05) and in every APK (`BuildConfig`). Treat as public.
- **Evidence:** `app/build.gradle.kts:41-45`; `git log -S` result `d652916 Aria 1.0.0`.
- **User impact:** anyone can use or burn the app's Last.fm quota and sign calls as the app; nothing user-private leaks.
- **Fix:** accept as public (remove the misleading comment) or rotate the key on Last.fm and read it from `local.properties`/CI env like the GitHub keys; rotate regardless because it is in history.
- **Effort:** S   **Depends on:** none
- **Done when:** comment is accurate and the old key is revoked.

### SEC-13 · Low · Code-read · Release builds fall back to the publicly known debug keystore
- **Problem:** `release` uses `keystore.jks` if present, else `debug` signing (committed `app/persistent-debug.keystore`, password `android`). The CI uploads an APK artifact even when `KEYSTORE_BASE64` is empty (forks, PR builds), signed with a key anyone has. Only publishing a GitHub release is gated on the secret. The official v3.9.68 APK is signed by `CN=iamutsavrajoria` (`apk-analysis.txt`), so no real user is affected today.
- **Evidence:** `app/build.gradle.kts:113-121,141-149`; `.github/workflows/android-build.yml:41-46,48-60`; `git ls-files app/persistent-debug.keystore`.
- **User impact:** an APK from a fork/PR build can be re-signed and installed as an "update" by anyone who obtained the public key.
- **Fix:** fail the release task when no real keystore exists on `main`/tag builds (`require(...)` in `signingConfig`), and add a CI step `apksigner verify --print-certs` comparing the SHA-256 to the expected one before publishing.
- **Effort:** S   **Depends on:** none
- **Done when:** a build without the secrets fails `assembleRelease` on main.

### SEC-14 · Low · Code-read · Exported components and broadcast actions reachable by any app
- **Problem:** (a) The widget receivers are exported and, besides `APPWIDGET_UPDATE`, declare the actions `PLAY_PAUSE/LIKE/NEXT/PREVIOUS`, forwarded to `MusicService` (`MusicWidgetReceiver.onReceive`, `MusicService.onStartCommand:5346-5361`), so any app can send them (skip tracks, toggle likes, shuffle). (b) `MusicService` is exported without permission (needed for media browsers; `onGetLibraryRoot` serves the library to any controller, and the like/radio/library commands are added only for authorised ones through `isAuthorizedController`). (c) `androidx.compose.ui.tooling.PreviewActivity` is exported in the release APK (`apk-analysis.txt`). (d) The `https://metroserverx.meowery.eu/listen` App Link uses `autoVerify` for a domain Aria does not own, so verification can never succeed.
- **Evidence:** `AndroidManifest.xml` widget receivers (`exported="true"` with custom actions), `:~130-138` for the Listen Together filter; `MusicWidgetReceiver.kt:50-79`.
- **User impact:** nuisance control by a local malicious app; no data exposure found.
- **Fix:** keep only `APPWIDGET_UPDATE` in the exported widget filters (button PendingIntents are explicit and need no filter); `debugImplementation(libs.compose.ui.tooling)`; drop `autoVerify` on the third-party host.
- **Effort:** S   **Depends on:** none
- **Done when:** `adb shell am broadcast -n com.aria.music/.widget.AriaModernWidgetReceiver -a com.aria.music.widget.NEXT` from another app does nothing; PreviewActivity is absent from the APK.

### SEC-15 · Low · Code-read · Backup rules: device transfer includes the token store; the comment says the opposite
- **Problem:** `data_extraction_rules.xml` `device-transfer` includes `file/datastore` (cookies, tokens). `backup_rules.xml` comment says the DataStore is left out. Cloud backup is limited to `song.db` (good).
- **Evidence:** `res/xml/data_extraction_rules.xml:6-8`; `res/xml/backup_rules.xml:2-5`.
- **User impact:** tokens move to a new phone over the transfer cable/Wi-Fi: arguably wanted, but contradicts the comment and the sync-cookie design (Google may invalidate the cookie on a new device).
- **Fix:** decide: drop the `datastore` line, or update the comment and document it.
- **Effort:** S   **Depends on:** none
- **Done when:** comment and rules agree.

### SEC-16 · Low · Code-read · Listen Together server list is fetched from the repo and not validated
- **Problem:** `ListenTogetherServers` in `init` downloads `app/server.json` from `raw.githubusercontent.com/.../main` using `GlobalScope`, and trusts `serverUrl` with no scheme check (`ws://` would be accepted). Control of the repo means redirecting every user's sessions.
- **Evidence:** `listentogether/ListenTogetherServers.kt:21-58`.
- **User impact:** low; depends on repo account security (enable 2FA).
- **Fix:** require `wss://` and a non-empty host before accepting; keep the built-in default as fallback.
- **Effort:** S   **Depends on:** none
- **Done when:** a `ws://` entry in server.json is ignored.

## Needs a real device
1. Sign in to YouTube, enable Aria Connect (default), then from a second device on the same Wi-Fi run `curl -X POST http://<phone>:45870/v1/sync -d '{}'` → after the fix: HTTP 401 and no cookie in any response (SEC-01/02).
2. Fresh install, `adb shell ss -ltnp | grep 45870` → expected: nothing listening until sync is turned on.
3. Create a manual backup with settings, unzip, search for the cookie string → expected: absent (SEC-03).
4. Enter an `http://` Navidrome address on mobile data → expected: warning/blocked (SEC-05).
5. Tap "Update" in the release APK on Android 14 → expected: "install unknown apps" prompt appears (SEC-08).
6. Turn off `allowFileAccess*` in the solver WebViews, play a new YouTube track → expected: stream resolves (SEC-11).
7. From a test app, send `com.aria.music.widget.NEXT` to the widget receiver → expected: ignored after SEC-14.

## Not checked
- Full `LanSyncManager` rest (remote polling, handoff client side, `dtoToMediaMetadata` fields): not read; would show whether handed-off items can carry arbitrary stream URIs.
- `handleDeepLinkIntent` (`MainActivity.kt:2046-2190`): only the start was read; auto-join of Listen Together from a link not traced.
- `QuickJsExecutor` and the extension/source "module" system (`data/sources/module/`): not read, so whether extension code is verified or sandboxed (network, file access) is unknown.
- Listen Together client protocol and message handling, `ListenTogetherActionReceiver`, `RecognitionLaunchActivity`, `MusicRecognizerTileService`: not read.
- Last.fm, ListenBrainz, Spotify `SpotifySessionManager`, Jellyfin API service: only key names and storage seen, not request code.
- Logging: only grepped; `Timber.DebugTree` is planted only in debug (`App.kt:122-124`) and no log line printing cookies/tokens was found, but `CookieManager` values flow through many files that were not read. The CrashHandler content (what a crash report contains and where it goes) was not read.
- Dependency advisories: no Gradle resolution possible offline; only the ffmpeg-kit notice checked. Versions in `libs.versions.toml` (okhttp, gson via retrofit 3.0.0, protobuf 4.36.2, media3 1.7.1, onnxruntime 1.28.0, quickjs-kt 1.0.14) were not matched against GitHub advisories.
- Git history: key/keystore/env file-add scan and token-pattern scan only; no manual review of all 70 diffs. Only `app/persistent-debug.keystore` was found committed (debug key).
- R8 rules and obfuscation strength (`proguard-rules.pro`), Android Auto head unit behaviour: not reviewed.

## Ideas (not defects)
- Add a "Security" screen listing what is stored (accounts, tokens) with per-service "forget" buttons and a "panic wipe".
- Run `apksigner verify` and `gitleaks` in CI; add Dependabot/Renovate security alerts (a `renovate.json` exists; its settings were not reviewed).
- `play-services-cronet` is a plain `implementation` (`app/build.gradle.kts:306`), so the FOSS flavour pulls a Google Play Services library; check against the F-Droid goal.

## Disagreements
None.
