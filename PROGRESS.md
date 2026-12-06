# PROGRESS.md

Last updated: 2026-12-06. Latest release: v1.0.18 (commit `3b4ffc5`, CI green).

Source of this file: the repository (code, commits, tags, releases, workflow runs) and the maintainer's design chat. Nothing below has been run on a phone by Claude. Every UI item is "compiles and passes CI" unless the maintainer says otherwise.

## Done

**Foundation and rebrand**
- Started from Echo Music's code, moved to a fresh repo with no Echo history. App renamed to Aria, package `com.aria.music`.
- Echo branding, donation and social links, update checker, Firebase config, birthday notification, mascot images and copyrighted preview art removed or replaced.
- Docs added: README, LICENSE (GPL-3.0), CODE_OF_CONDUCT, CONTRIBUTING, SECURITY, PRIVACY_POLICY, CREDITS (Echo Music, Meld and others), issue and PR templates.
- Aria purple theme as default, new main icon, 9 selectable alternate icons (Prism, Gold, Dusk, Frost, Aurora, Sakura, Summit, Pulse, Chrome), icons re-cut to match the main icon's size, bigger notification icon.

**Spotify and recommendations**
- Meld's Spotify recommendation engine ported into Aria and wired to Home. Spotify is used for taste data only. Playback always goes through YouTube Music.
- "Recommended for you" mixes YouTube and Spotify picks with no source labels. "Your top artists" row and "Music videos for you" row added.
- "Save likes to" setting (YouTube, Spotify or both) in Settings > Account. Spotify likes are matched by title, artist and length.

**Library and menus**
- Playlist grid/list toggle, playlist folders, multi-select to move or delete playlists. Database version 49.
- "Details" in the top row of every song menu. Song menu three-dot button fixed for Spotify playlists and Liked Songs. "Aria Connect" removed from the song menu.

**Navigation, Home and player**
- Liquid-glass floating bottom bar: Profile (left) | Home, Search, Library | Settings (right). Identify merged into Search. Podcasts removed from the bar.
- Profile screen (accounts, Wrapped, history, stats).
- Floating header: history pill, greeting with first name, Listen Together pill, all theme-aware.
- Spinning-disc carousel with 10 featured songs. Smooth swipe, tap plays only that song, never pauses.
- New Search genre cards. Taller mini player. Download button next to the sleep timer.
- New Settings home (profile card, quick tiles, coloured groups).

**Build and release**
- Signed release APK built on every push to `main` and published as a GitHub Release `v1.0.<run>` with notes, install steps and SHA-256. In-app updater points at the repo's releases.
- Private release key stored in GitHub Secrets (trailing-newline bug in `KEY_ALIAS` handled in the workflow).
- Automatic dependency-update PRs turned off in the config.

## In progress

Owners: A = coordinator account, B and C = worker accounts. Rules are in `CLAUDE.md`.

| ID | Task | Owner | Branch | Status |
| :-- | :-- | :-- | :-- | :-- |
| T1 | Library with three tabs (Aria, YouTube, Spotify), each loading its whole library: playlists, folders, albums, liked songs | A | `feature/T1-library-tabs` | Claimed. Code read. Blocked on the Aria vs YouTube tab split decision. No app code yet. |

## Next tasks (small, in priority order)

Order follows the maintainer's request list. Only the coordinator (A) reorders this list. To claim a task, fill Owner and Branch, then move it to "In progress".

| ID | Task | Owner | Branch |
| :-- | :-- | :-- | :-- |
| T2 | Welcome screen on first launch: Continue with Spotify, Continue with Google, Continue as guest (guests get general YouTube Music picks). Settings > Account lets guests sign in later. | | |
| T3 | Smart Shuffle: while shuffling, insert a recommended song every 3-4 songs, marked with a sparkle, with an on/off setting. | | |
| T4 | More Home sections, merged across both services: Jump back in, Your mixes, Forgotten favourites, More like [artist], New releases, Charts/Trending, Throwback, Mood rows, Live performances, Your playlists. Maintainer to confirm the list first. | | |
| T5 | Redesign the queue screen and the song info screen (they still look like Echo). | | |
| T6 | Icon size and shape pass, font and shape tweaks across the app. | | |
| T7 | Add a "not affiliated with YouTube, Google or Spotify" notice (README and About) and a short privacy note on what goes to Google, Spotify and the upstream servers. | | |
| T8 | Better Spotify to YouTube matching: penalise live and sped-up versions, and let the user correct a wrong match. | | |
| T9 | Aria's own taste learning: weight what the user plays, skips and likes in Aria on top of YouTube and Spotify data. On device only. | | |
| T10 | Release polish once the app is tested on a phone: real screenshots in the README, a CHANGELOG, and a smaller arm64 APK next to the universal one. | | |
| T11 | CI and release fixes: tag releases at the built commit (`--target "$GITHUB_SHA"`), run the other modules' tests and Spotless in CI. | | |

## Handoff notes

One block per active task, written by its owner after every push. Replace the template text. Move the block to "Done" when the task is merged.

```
### T1 (owner A, branch: feature/T1-library-tabs)
Last updated: 2026-12-06
Done so far: branch created from docs/add-claude-md-and-progress (it holds PROGRESS.md, which is not on main yet). Read the Library code. No app code written.
Findings:
- LibraryScreen.kt already has a 2-page pager (enum LibrarySourceTab: IN_APP, SPOTIFY) under a filter chip row. IN_APP shows LibraryMixScreen, SPOTIFY shows LibrarySpotifyScreen.
- LibrarySpotifyViewModel loads only the first 50 playlists (Spotify.myPlaylists(limit = 50)) and only the liked-songs count. No albums, artists, folders or paging.
- Room PlaylistEntity has browseId (set for YouTube-synced playlists), isLocal, isEditable. SongEntity has liked and likedDate. Liking a song also calls YouTube.likeVideo, so there is one liked flag, not separate Aria and YouTube ones.
Half-done: nothing.
Next exact step: wait for the maintainer to decide what the "Aria" tab holds versus the "YouTube" tab (question asked in chat). Then: (1) add a third LibrarySourceTab, (2) page Spotify playlists, albums, artists and liked songs in LibrarySpotifyViewModel, (3) split the in-app data by browseId/isLocal per the decision.
Files touched: PROGRESS.md only
Failed or blocked: blocked on the Aria versus YouTube split decision
```

## Known bugs / decisions

**Decisions**
- Aria (this repo) replaces the earlier from-scratch `Aria-Music` repo. That repo is untouched.
- License is GPL-3.0. Echo Music and Meld stay credited in `CREDITS.md` and About.
- Spotify provides taste data only. Playing songs on Spotify to add to its history is not built, because it breaks Spotify's terms.
- YouTube listening history is reported when signed in with Google. Spotify Wrapped cannot count Aria plays.
- Echo's servers are still used for the audio extension, animated covers and the Listen Together server list. They are credited. Listen Together also uses a Metrolist server.
- Podcasts are reached through Search. Identify lives inside Search.
- The glass bottom bar is Echo's floating bar with Profile and Settings circles added.
- Builds from before v1.0.12 were signed with a different key. Users must uninstall once.

**Known bugs and risks**
- Nothing since the redesign has been tested on a phone. Release builds use code shrinking, which can break things only on a device.
- Release tags look wrong. `v1.0.17` and `v1.0.18` point at the same commit, and `v1.0.14` and `v1.0.16` have no tag. `gh release create` in the workflow has no `--target`, so tags follow the latest `main` instead of the built commit (likely cause, not yet confirmed).
- CI runs only `:core`, `:lyrics` and `:app` tests. The `playback`, `domain`, `usbaudio`, `audio-dsp`, `dsp-core`, `innertube`, `metadata`, `canvas` and `lrclib` tests are never run. Spotless is not checked in CI either.
- Six old Dependabot PRs (#1 to #6) are still open.
- `app/build.gradle.kts` hard-codes Last.fm key and secret strings, and the debug keystore (`app/persistent-debug.keystore`, password `android`) is committed. The debug one is intentional. Whose Last.fm keys these are is unknown.
- Stray files in `app/`: `reply_next.json` (a captured YouTube response) and `server.json` (still names "Metrolist Server"). Neither looks used.
- Leftover upstream hosts in code: `canvas.echomusic.fun` (`ariacanvas`), `320kbps.echomusic.fun` (`ExtensionSettings.kt`), `metroserverx.meowery.eu` (Listen Together, manifest, `app/server.json`).
- Spotify features use Spotify's private web API and can break without notice. Likes are matched to Spotify by title, artist and length, so a wrong version is sometimes picked.
- Google sign-in inside the app may be blocked ("This browser may not be secure").
- Tapping a Spotify album or artist opens the YouTube Music result of a name search, which can be the wrong one.
- Bulk-deleting playlists synced with YouTube Music also deletes them there.
- If the bottom bar hides on scroll, the mini player could leave a gap below it (flagged earlier, not confirmed on a device).
- Bundled model files (`beat_this_final0_q8.onnx`, `vocals_umxhq_int8.onnx`) have no license entry in `CREDITS.md`.
- Pulling future changes from Echo into this repo would conflict with the Room database changes (folders, version 49).
