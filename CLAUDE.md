# CLAUDE.md

Guidance for working in this repository. Everything here is based on what is in the repo. Open questions are at the bottom, and are not guessed.

## Project goal

Aria is a free, open-source (GPL-3.0) Android music player, written in Kotlin with Jetpack Compose and Material 3. It combines the best features of existing open-source players in one app:

- **Playback** comes from YouTube Music (ad-free, background, gapless, crossfade).
- **Home recommendations** come from YouTube Music and Spotify, merged into one feed. Spotify is only a taste source. Every Spotify track is matched to a YouTube Music track and plays from there. No Spotify Premium is needed.
- **Player features**: synced lyrics from several providers, equalizer, skip-silence, sleep timer, offline downloads, song recognition, Listen Together, Android Auto, widgets.

It is built on [Echo Music](https://github.com/EchoMusicApp/Echo-Music) (base app) and [Meld](https://github.com/FrancescoGrazioso/Meld) (Spotify recommendation engine). Both are GPL-3.0 and credited in `CREDITS.md`. The user-facing product has been renamed and redesigned. Do not remove the credits or license notices (the GPL requires them).

Maintainer: `@iamutsavrajoria`. The README, `PRIVACY_POLICY.md`, `SECURITY.md` and `CONTRIBUTING.md` describe the public-facing side.

## Tech stack

- Kotlin 2.3.10, Jetpack Compose (1.10.2) with Material 3 (1.5.0-alpha18), Compose compiler plugin.
- Android Gradle Plugin 9.0.0, Gradle wrapper 9.8.2, JDK 21 (toolchain pinned in `gradle/gradle-daemon-jvm.properties`).
- `compileSdk` 37, `targetSdk` 36, `minSdk` 26 (Android 8.0+). NDK 28.2.13676358.
- Hilt (DI) with KSP, Room 2.8.5 (database version 49, schemas exported to `core/schemas/`), DataStore, WorkManager.
- Media3 / ExoPlayer 1.7.1 (playback, session, HLS, Cronet), Coil 3 (images), Ktor and Retrofit (network), Protobuf lite, kotlinx.serialization.
- Native code: `usbaudio` (CMake, USB DAC output) and `app/src/main/cpp/vibrafp` (song-recognition fingerprinting).
- Other: ONNX Runtime (on-device models in `app/src/main/assets/*.onnx`), FFmpeg Kit, QuickJS (JavaScript solver in `app/src/main/assets/solver/`), Lottie, Haze (glass blur).
- Formatting: Spotless with ktfmt (Google style). Dependencies are in `gradle/libs.versions.toml` and some are declared inline in `app/build.gradle.kts`.
- CI: GitHub Actions (`.github/workflows/android-build.yml`).

## Folder structure

Gradle modules (see `settings.gradle.kts`):

| Module | Purpose |
| :-- | :-- |
| `app` | The Android application: UI, ViewModels, services, Spotify integration, settings. Packages `com.aria.music` (most code) and `com.aria.app` (newer code: Spotify queue and recommendation use case, Jellyfin/Navidrome clients, some screens). Also `com.dpi` (density scaling). |
| `core` | Room database (`com.aria.music.db`), repositories, mappers to domain models. Depends on `innertube`, `metadata`, `domain`. |
| `domain` | Plain domain models, repository interfaces and use cases (e.g. quick picks, local mix). |
| `innertube` | YouTube Music client (package `com.music.innertube`). |
| `metadata` | Song and artist text cleaning rules. |
| `playback` | Playback engine pieces: crossfade, queues, chunked data source. Depends on `core`, `audio-dsp`, `dsp-core`, `usbaudio`. |
| `audio-dsp`, `dsp-core` | Audio processors and DSP maths (equalizer, stereo widener, filters). |
| `usbaudio` | USB audio output driver (Kotlin and C++). |
| `lyrics` | Lyrics orchestration and translation. Providers: `lrclib`, `kugou`, `betterlyrics`, `simpmusic`, `youlyplus`, `paxsenixlyrics`, `unison`. |
| `canvas`, `applecanvas`, `ariacanvas`, `artistvideo` | Animated artwork and artist video providers. |
| `shazamkit` | Song recognition client. |

Inside `app/src/main/kotlin/com/aria/music/`: `ui/` (screens, components, menus, player, theme), `viewmodels/`, `playback/` (`MusicService`, downloads), `spotify/` (auth, session, recommendation engine, mapper), `generate/` (recommendation scoring and taste profile), `listentogether/`, `localmedia/`, `recognition/`, `widget/`, `constants/` (settings keys), `utils/`, `di/`.

Build flavors in `app`: two dimensions, `variant` (`foss` default, no Google Play Services; `gms`, with Firebase and Cast) and `abi` (`universal`, `arm64`, `armeabi`, `x86`, `x86_64`). Flavor-specific code is in `app/src/foss` and `app/src/gms`.

Other files: `CREDITS.md`, `PRIVACY_POLICY.md`, `SECURITY.md`, `CONTRIBUTING.md`, `.githooks/pre-commit`, `.github/` (issue and PR templates, workflow).

## How to run and test

Requirements: JDK 21, Android SDK (API 36, plus compileSdk 37 platform), NDK 28.2.13676358, and a `local.properties` with `sdk.dir` (copy `local.properties.template`). A first build downloads many dependencies.

```bash
# Format (run before every commit)
./gradlew spotlessApply

# Build a debug APK (what CONTRIBUTING.md asks for)
./gradlew assembleUniversalFossDebug

# Build the release APK (what CI publishes)
./gradlew assembleUniversalFossRelease     # output: app/build/outputs/apk/

# Unit tests: exactly what CI runs
./gradlew :core:testDebugUnitTest :lyrics:testDebugUnitTest :app:testUniversalGmsDebugUnitTest
```

- Other modules have tests too (`playback`, `domain`, `usbaudio`, `audio-dsp`, `dsp-core`, `innertube`, `metadata`, `canvas`, `lrclib`) but CI does not run them. Run them with `./gradlew :<module>:testDebugUnitTest`.
- Tests are JUnit 4, with Robolectric 4.14.1 for Android classes and `kotlinx-coroutines-test`. There are no instrumented tests.
- There is no emulator in cloud sessions, so UI changes can only be verified by compiling, running unit tests, and having the maintainer install the APK and send screenshots.
- To enable the formatting hook locally: `git config core.hooksPath .githooks`. It runs `spotlessApply` and re-adds changed `.kt` and `.kts` files.
- CI runs on push and PR to `main`. Every push to `main` builds a signed release APK and publishes a GitHub Release named `v1.0.<run number>`, but only when the `KEYSTORE_BASE64` secret exists. Secrets used: `KEYSTORE_BASE64`, `KEY_ALIAS`, `KEY_PASSWORD`, `STORE_PASSWORD`. Release notes come from the bullet lines in commit bodies.

## Coding rules

Rules come from `CONTRIBUTING.md`, `.editorconfig`, the PR template and the build files:

1. Kotlin and Jetpack Compose with Material 3. Follow the patterns of the area you are changing. Add no new dependency unless clearly needed.
2. Format with Spotless (ktfmt, Google style). Compose function names may be uppercase. Wildcard imports and long lines are allowed (see `.editorconfig`).
3. Keep each change focused on one thing. Branch from `main` and open a pull request using the template. UI changes need before/after screenshots.
4. **Commit message bodies**: user-visible changes go as `- ` bullet lines in the commit body. The release workflow copies them into the GitHub release notes, so write them for users.
5. **Database**: any Room schema change needs a version bump in `MusicDatabase.kt`, an `AutoMigration` (with a spec if columns are renamed or removed) and the generated schema JSON committed in `core/schemas/`. Never edit old schema files. Add a migration test like `Migration47To48Test`.
6. **Settings keys** live in `app/.../constants/`. Keep the existing DataStore key names unless migrating.
7. **Licensing**: Aria is GPL-3.0. Only port code under a compatible license, keep its license headers, and add the project to `CREDITS.md` in the same PR. Keep the Apache headers in the backdrop UI files.
8. **No Echo branding in user-facing text.** The app name, package (`com.aria.music`), strings and links must say Aria. Credit lines in `CREDITS.md` and About are the only exception.
9. **Secrets**: never commit signing keys, passwords or API keys. Use `local.properties` or environment variables (as `GH_CLIENT_ID` already does).
10. Do not use or copy real artist photos, album covers or song names in bundled assets (they were removed once for copyright reasons).
11. Both flavors must compile. Code that needs Google Play Services goes in `app/src/gms`, with a stub in `app/src/foss`.
12. Do not claim UI work is verified without screenshots from a device. Say what was only compiled.

## Working with several Claude accounts

Three Claude accounts may work on this repo. Account A is the **coordinator**. Accounts B and C are **workers**. All of them follow these rules. Usage limits can cut a session off at any time and an agent cannot see how much is left, so the repo must always say where work stands.

1. **Start every session** by reading this file and `PROGRESS.md`, then `git fetch` and list remote branches. Another account's latest handoff lives on its own branch until merged, so read it with `git show origin/<branch>:PROGRESS.md`. Continue the "In progress" row you own or were handed. Otherwise claim the top unclaimed task.
2. **Claim before coding.** The pushed branch is the claim. First run `git ls-remote origin 'refs/heads/*<task-id>-*'`. If a branch for that task exists, it is taken, so pick another. Otherwise create `feature/<task-id>-<short-name>` (or `fix/...`) from the latest `main` and push it straight away, with your Owner and Branch filled in on the task's row in `PROGRESS.md`.
3. **One task, one branch**, named `feature/<task-id>-<short-name>` or `fix/<task-id>-<short-name>`. Branch from the latest `main`. Never push to `main`: every push to `main` builds and publishes a signed release.
4. **Keep tasks small** (a few files, one build). Commit and push after each working step, not only at the end.
5. **Update the handoff after every push**, in the same commit: set your row's Status, and rewrite your block under "Handoff notes" in `PROGRESS.md` (what is done, what is half-done, the next exact step, files touched, anything that failed). If the limit hits, the next agent must be able to continue from that block alone.
6. **Only edit your own rows and your own handoff block** in `PROGRESS.md`. Only the coordinator reorders "Next tasks" or edits the Decisions list. Workers add new bugs to "Known bugs" as one line each. This keeps merge conflicts small.
7. **Taking over:** if a branch has a handoff block but no recent push, the maintainer will tell you to take it. Continue on the same branch, do not start a copy, and change the Owner in the row.
8. **Finish** by opening a pull request into `main` using the PR template, marking the task Done in `PROGRESS.md`, and moving its handoff block to "Done". The maintainer merges.
9. Never mark UI work as verified. Say "compiles, not tested on a device".

## Open questions (not guessed)

- Which GPL-compatible license, if any, covers `app/src/main/assets/beat_this_final0_q8.onnx` and `vocals_umxhq_int8.onnx`? `CREDITS.md` does not list them.
- Is `com.aria.app` versus `com.aria.music` (and `com.music.innertube`, `com.dpi`) an intended split, or leftover from the upstream projects? Not documented.
