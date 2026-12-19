# Aria data flow

Hosts found in the source code, grouped by purpose. This is generated from reading the code,
not from network traffic captures; a host listed here is contacted only when the related
feature is used or enabled.

Aria has no telemetry, analytics or ads of its own. Listening history, likes and playlists are
stored in the on-device database. They leave the device only through the features below.

| Feature | Hosts | What is sent |
|---|---|---|
| YouTube Music search, playback, browse | music.youtube.com, www.youtube.com, s.youtube.com, googlevideo.com | Search text, video ids, device/client info that YouTube requires, your YouTube login cookie if you sign in |
| Thumbnails | YouTube/Google image CDNs | Image requests (your IP address is visible to the CDN) |
| Spotify import and home | open.spotify.com (and Spotify web endpoints) | Your Spotify login cookie, playlist and track requests |
| Lyrics | lrclib.net, lyrics.kugou.com, lyrics.paxsenix.org, api-lyrics.simpmusic.org, lyricsplus mirrors, lyrics-api.boidu.dev, unison.boidu.dev, music.apple.com / amp-api.music.apple.com | Track title, artist, album, duration |
| Scrobbling (optional) | ws.audioscrobbler.com (Last.fm), api.listenbrainz.org | Track metadata and play time, with your own token |
| Song recognition (optional) | amp.shazam.com | A short audio sample |
| Translation / AI features (optional) | openrouter.ai, api.mistral.ai, api.deepl.com | Text to translate or prompt, with your own API key |
| Discord presence (optional) | discord.com, cdn.discordapp.com | Now-playing details |
| Charts / artwork extras | rss.applemarketingtools.com, resources.tidal.com, api.tidal.com | Region and track queries |
| Update check | api.github.com, raw.githubusercontent.com | App version request. Updates are downloaded from ariamusicstudio.netlify.app |

Matches between Spotify and YouTube tracks (`aria_spotify_matches`) are stored only on the device.

To remove local data: Settings, Storage / Backup and restore, or clear the app data in Android settings.
