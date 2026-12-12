<div align="center">

<img src=".github/assets/aria-icon.png" alt="Aria" width="128" height="128" />

# Aria

**YouTube Music streaming with Spotify-style recommendations, in one free and open-source Android app.**

[![Build](https://img.shields.io/github/actions/workflow/status/iamutsavrajoria/Aria/android-build.yml?branch=main&label=build&style=for-the-badge)](https://github.com/iamutsavrajoria/Aria/actions/workflows/android-build.yml)
[![License](https://img.shields.io/github/license/iamutsavrajoria/Aria?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-7C4DDB?style=for-the-badge&logo=android&logoColor=white)](#download)
[![Stars](https://img.shields.io/github/stars/iamutsavrajoria/Aria?style=for-the-badge&color=7C4DDB)](https://github.com/iamutsavrajoria/Aria/stargazers)

</div>

---

## About

Aria brings together the best features of existing open-source music players in one app:

- **YouTube Music's catalogue** for playback.
- **Spotify's recommendations** on your Home screen.
- **A full-featured player** with lyrics, downloads, an equalizer and more.

There are no ads and no account is required. Spotify Premium is not needed either.

Developed by [@iamutsavrajoria](https://github.com/iamutsavrajoria).

---

## Features

<details open>
<summary><b>Home that knows your taste</b></summary>
<br>

- **Spotify recommendations.** Connect a free Spotify account and Home fills with Spotify's picks for you: your top tracks and artists, your playlists and new releases from artists you follow.
- **Mixed with YouTube Music.** Keep Listening, Recommended, Discover, New Releases and Made for You rows draw on both sources, ranked by your own listening. The ranking runs on your phone; nothing about your listening is uploaded.
- **See more pages** for every row, with a Show on Home switch, and a Customise Home screen to reorder rows.
- **Plays everywhere.** Every Spotify track is matched to YouTube Music and plays instantly.

</details>

<details>
<summary><b>Podcasts, kept apart from music</b></summary>
<br>

- **A tab of its own:** Keep Listening, your shows, latest and recommended episodes, top podcasts and genres.
- **Separate from music:** episodes never appear in the Disc carousel, Top Tracks, Keep Listening or your music recommendations.
- **Plays from YouTube Music.**

</details>

<details>
<summary><b>Player</b></summary>
<br>

- **Playback:** ad-free background playback, gapless playback and crossfade.
- **Lyrics:** synced lyrics from several sources, with word-by-word timing and translation.
- **Sound:** equalizer, volume normalisation and skip-silence.
- **Extras:** sleep timer, playback speed and pitch control.
- **Hi-res audio** through extension sources.

</details>

<details>
<summary><b>Library</b></summary>
<br>

- **Playlist folders:** group your playlists into real folders.
- **Multi-select:** select several playlists to delete them or move them into a folder.
- **Views:** switch between grid and list.
- **Song details:** open the full info for any song from its menu.
- **Import:** bring in playlists from Spotify.

</details>

<details>
<summary><b>Everything else</b></summary>
<br>

- **Offline:** offline downloads and local files.
- **Song recognition:** find out what's playing around you.
- **Home-screen widgets** and Android Auto.
- **Listen Together:** listen in sync with friends.
- **Your look:** Material You theming, a dark mode with pure black, and selectable app icons.
- **Backup and restore.**

</details>

---

## Download

Aria is built automatically on every change.

1. Open the [latest build](https://github.com/iamutsavrajoria/Aria/actions/workflows/android-build.yml) and select the most recent successful run.
2. Download **Aria-APK** from the *Artifacts* section.
3. Unzip it and install the APK. Allow installs from unknown sources if Android asks.

Requires Android 8.0 or newer.

---

## Connecting Spotify

1. Tap **Connect Spotify** on Home, or go to **Settings → Account**.
2. Sign in with your Spotify account. A free account is enough.
3. Go back to Home and pull down to refresh.

Aria only reads your listening data to build recommendations. Nothing is posted to your Spotify account.

---

## Building from source

Requirements: **JDK 21** and the **Android SDK** (API 36).

```bash
git clone https://github.com/iamutsavrajoria/Aria.git
cd Aria
./gradlew assembleUniversalFossRelease
```

The APK is written to `app/build/outputs/apk/`.

---

## FAQ

<details>
<summary><b>Do I need Spotify Premium or YouTube Music Premium?</b></summary>
<br>

No. Aria works with free accounts and without any account at all. Spotify is only used for recommendations.

</details>

<details>
<summary><b>Is my data sent anywhere?</b></summary>
<br>

No, Aria has no analytics or tracking. See the [Privacy Policy](PRIVACY_POLICY.md).

</details>

<details>
<summary><b>Why isn't Aria on the Play Store?</b></summary>
<br>

Apps that stream from YouTube aren't allowed there. Download Aria from this repository.

</details>

---

## Contributing

Bug reports, ideas and pull requests are welcome. Please read the [Contributing Guide](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md) first.

To report a security issue, follow the [Security Policy](SECURITY.md).

---

## Credits

Aria builds on the work of other open-source projects. See [CREDITS.md](CREDITS.md).

---

## Disclaimer

Aria does not host or distribute any media. It is an independent client and is not affiliated with, endorsed by or sponsored by YouTube, Google or Spotify. All trademarks belong to their owners. Please support the artists you love.

---

## License

Aria is free software licensed under the [GNU General Public License v3.0](LICENSE). You may use, study, share and modify it. Any distributed modified version must also be released under GPL-3.0 with its source code.
