# UI design

**Score: 64/100.** The app has a coherent dark base (surface about #1B181F on #0F0D12, lavender primary, 22 dp cards, pill chips) and the settings lists, Library and Search mood tiles are tidy. It loses points for: floating chrome (top pill, collapsed nav buttons, mini player) laid over content with no scrim, so text and icons collide; a phone layout stretched unchanged onto tablets; four different empty-state treatments and some screens with no loading/empty/error state at all; hero titles on album/artist pages fighting the artwork; widgets that clip their own controls; and a rainbow of hard-coded icon colours that will fight the monochrome/AMOLED/glass themes the owner wants. No Critical or High issue found: nothing here blocks a release, it is polish and consistency. 100 would need: one scrim/glass rule for floating chrome, a tablet max-width/two-pane pass, one empty-state component with CTA, tokenised badge colours, widget sizing fixed.

**Coverage:** looked at all 12 phone sheets, all 24 tablet sheets and the widget sheet (every screenshot name appears in the table below); opened originals only for pixel checks (settings subtitle contrast measured 7.65:1, fine, so no contrast finding). Read code for: Material3SettingsGroup.kt, HomeScreen.kt (Spotify card), MiniPlayer.kt (title rows, width), EmptyPlaceholder.kt, AmbientSettingsScreen.kt, AlbumScreen.kt (hero), floating nav files (grep), widget XML (grep), reduced-motion grep. NOT done: no device, so motion/animation feel, the Apple-style player in motion, glass/blur rendering and dynamic colour are unchecked. Screenshots are v3.8 (4bf9398); main has 3 later commits (settings cleanup `27be409`, mini-player swipe `e148d99`, readable player). Findings on those areas are marked with the caveat. The emulator was signed out, so empty states are expected; the findings are about how they are drawn. Colour/theming, accessibility and copy are other roles' areas; I touch them only where they show up visually.

## Screen-by-screen scores
Score is out of 10 for the screenshot as seen (phone unless noted).

| Screen (screenshot) | Score | Main problem |
|---|---|---|
| Welcome (welcome) | 8 | Good hierarchy; waveform icon differs from About/launcher note icon (UI-13) |
| Home, disc carousel (home, home-with-mini-player) | 8 | Strong. Wrapped card and Spotify card stack above fold (UI-10) |
| Home scrolled (home-2..5) | 6 | Top "Good night" pill and disc title overlap content; Spotify card blank green circle (UI-01, UI-10) |
| Search idle / results (search_input, search-results) | 7 | Mood tiles good; second chip row (All/Spotify/YouTube) stacks under first, floating buttons overlap list (UI-01) |
| Item menus (menu-song/album/artist/online-playlist) | 8 | Bottom sheet fine; album sheet only two action tiles vs 3-4 elsewhere (uneven grid) |
| Library (library, library-songs/albums/artists/playlists/podcasts) | 6 | Three stacked filter rows; "X Albums" chip reads as a close button; empty list under "Playlists" heading blank (UI-12, UI-04) |
| Podcasts (podcasts, podcasts-2) | 7 | Dense but fine; "Top Podcasts" page shows bare "Loading…" (UI-04) |
| Album (album, album-2/3) | 5 | Title/artwork collision, title under status bar (UI-03) |
| Artist (artist, artist-2/3) | 6 | Hero fine; duplicated name (top bar + heading) in artist-2; nav pill over album row (UI-01) |
| Online playlist (online-playlist, -2, -3) | 6 | Floating buttons over rows; 2-line cover/title crop on art with baked-in text |
| Playlist auto/top/bottom/cached (auto_playlist-*, top_playlist-50, bottom_playlist-50, cache_playlist-cached) | 4 | "The playlist is empty" with no action, wrong wording for Liked/Downloaded (UI-05) |
| Local songs (local_songs) | 7 | Good empty state with CTA; the best in the app |
| Charts (charts_screen, tablet too) | 2 | Fully blank, no title content, no state (UI-04) |
| Now playing (now-playing, lyrics, player-menu, sleep-timer) | 7 | Title/artist left-clipped in captures (UI-11); owner keeps this design |
| Mini player (mini-player, home-with-mini-player) | 7 | Title hard-cut "Chri", 340 dp max width (UI-11) |
| Queue (queue) | 7 | Clean; shuffle/repeat/radio segmented row good |
| Music Flow (music_flow) | 8 | Full-bleed art good; tiny "View artist" pill (about 24 dp tall) |
| Recognize / history (recognition*, recognition_history) | 7 | Plain; recognition screen mini player shows "You All I Wan" glitch mid-transition |
| Profile / Stats (profile, stats) | 6 | Three left-aligned "0 Songs/0 Artists/0 Albums" lines feel unfinished; stat chips clipped "3 m" at right |
| Wrapped (wrapped) | 6 | Teal #00F5D4-like accent unrelated to theme; empty state is a full screen (UI-14) |
| Listen Together (listen_together*) | 7 | Fine; note text is 12 sp centred, low weight |
| Mood and Genres (mood_and_genres) | 6 | Flat grey text tiles vs the colourful tiles in Search for the same data (inconsistent) |
| New releases (new_release*) | 6 | Titles clipped mid-word in 2 columns ("ise of Humor"), mid-scroll or layout crop |
| Settings hub (settings, -2, -3) | 8 | Good: search, profile card, 2x2 tiles |
| Settings sub-pages (account, ai, appearance, content, player, privacy, music flow, listening summary, lastfm, discord, jellyfin, navidrome, backup, update, about) | 6 | Uniform but rainbow badges, uneven header styles, inline squeezed sliders (UI-07, UI-08) |
| Theme & Colors (settings-appearance-theme) | 6 | Purple section headers unlike every other page; Dynamic switch and swatches float (UI-07) |
| Customise Home (home_layout*) | 5 | Three controls per row, long list (UI-09) |
| Liquid Glass settings (liquidglass*) | 5 | 20+ near-identical rows, "Manage X settings" repeated as description |
| App Icon / App Font (app_icon, font) | 8 | Clear grid, good preview |
| Equalizer (settings-equalizer*, equalizer dialog) | 6 | Radial control good on phone; disabled chips unreadable; tablet circle clipped (UI-02) |
| Update screens (update, update-available, settings-update) | 6 | Full-screen salmon "!" error; tablet content in left 45% (UI-02) |
| Changelog (settings-changelog) | 3 | Error state, empty chip only (code path at changelogscreen.kt:354) |
| Commits (settings-commits*) | 7 | Dense but readable; avatars 36 dp, subtitle 11 sp |
| Uptime (uptime) | 7 | Clear; green status text only 12 sp |
| Login / Spotify login (login, settings-spotify_login) | 6 | WebViews: white/green off-theme, expected; cannot fix |
| Widgets (widgets-01) | 4 | Clipped controls, empty-state placeholders (UI-06) |
| Tablet, all of the above | 4 avg | Phone layout stretched (UI-02) |

## Findings

### UI-01 · Medium · Verified · Floating chrome overlays content with no scrim
- **Problem:** the collapsed bottom buttons (home + settings), the full nav pill and the mini player float over the list with no backdrop. Scrolling text runs straight under the icons. The top "Good night"/title pill does the same over the Home content.
- **Evidence:** phone/online-playlist-3.png (home icon sits on top of "Best of A... Hindi Roma..."), phone/album-3.png, phone/search-results.png (nav pill over "Naina"/"Tum Hi Ho"), phone/artist-3.png (buttons over album art row), phone/home-3.png and tablet/home-4.png (top pill overlaps the Spotify card title and button), tablet/home-with-mini-player.png (mini player covers the Spotify card text). Nav code: app/src/main/kotlin/com/aria/music/ui/component/FloatingNavBar.kt, FloatingNavigationToolbar.kt:215 and floatingtabbar/FloatingTabBar.kt:622.
- **User impact:** icons are hard to see over busy rows, accidental taps land on rows beneath, last list items are hidden. It looks unfinished next to the clean Home.
- **Fix:** keep the pop up/down behaviour (owner decision). Give the collapsed buttons and the top pill a surface: `containerColor = surfaceContainerHigh.copy(alpha = 0.92f)`, 1 dp `outlineVariant` border, 3 dp shadow (M3 floating toolbar uses a container colour, see https://m3.material.io/components/toolbars/overview). Add a 24 dp bottom gradient scrim (`Brush.verticalGradient(Transparent, background)`) behind the whole nav area. Ensure list `contentPadding.bottom` is nav height + 16 dp so the last row can scroll clear.
- **Effort:** M   **Depends on:** none
- **Done when:** on the album, playlist and search-results screens no row text is visible through the home/settings buttons, and the last row scrolls fully above the bar.

### UI-02 · Medium · Verified · Tablet: phone layout stretched, no max width or two-pane
- **Problem:** on the tablet every list row spans the full width (title left, switch 800+ dp away), the Update screen is a narrow left-aligned column with the right half empty, the radial equalizer overflows and is clipped, text stays 12-14 sp so it looks tiny, and the Library/Account/Settings screens are not split into panes. Only the nav (480 dp) and mini player (340 dp) are width-limited.
- **Evidence:** tablet/settings.png and settings-*.png (rows edge to edge), tablet/update.png and update-2.png (content in left 45%, buttons "Later/Update" left half), tablet/settings-equalizer-2.png and -3.png (circle cut off by the screen edge), tablet/account.png (8 skeleton cards in a single row), tablet/album-3.png, tablet/queue.png; code: only 14 mentions of window size in ui/ (`grep -rn "WindowSizeClass\|screenWidthDp"`), `widthIn(max = 480.dp)` at FloatingNavigationToolbar.kt:215, `widthIn(max = 340.dp)` at MiniPlayer.kt:446. Large-screen guidance: https://developer.android.com/docs/quality-guidelines/large-screen-app-quality and https://m3.material.io/foundations/layout/applying-layout/window-size-classes.
- **User impact:** tablet and foldable users get a stretched phone app; reading a row means scanning 800 dp.
- **Fix:** wrap every settings/detail screen content in `Modifier.widthIn(max = 640.dp).align(CenterHorizontally)` (one shared `AriaScreenColumn`). At `WindowWidthSizeClass.Expanded` (>= 840 dp) show Settings as list (360 dp) + detail pane (use `ListDetailPaneScaffold`), Library as 2-column grid. Cap the equalizer circle at `min(maxWidth, 360.dp)`. Make the Update screen `fillMaxWidth()` with the same cap, centred.
- **Effort:** L   **Depends on:** none
- **Done when:** at 1280x800 dp no row is wider than 640 dp, Update and Equalizer are centred and unclipped, Settings shows two panes.

### UI-03 · Medium · Verified · Album/artist/playlist hero: title fights the artwork and the status bar
- **Problem:** the 30 sp bold title is drawn directly on the cover. When the cover has baked-in text ("ARIJIT SINGH" banner) the two texts overlap and the title is unreadable; when scrolled the title slides under the status bar clock.
- **Evidence:** phone/album.png and album-2.png (title "Arijit Singh (All Time Hits)" over huge "ARIJIT SINGH" lettering; in album-2 the first line collides with "2:18"), tablet/album.png; code AlbumScreen.kt:310-320 (`headlineMedium`, `fontSize = 30.sp`, `onSurface` colour over a gradient from line 270). The gradient is evidently too short for a long two-line title.
- **User impact:** the most visited detail screen looks messy; text over images can fail WCAG 1.4.3 (4.5:1) when the art is light. https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html
- **Fix:** put the title below the hero image (on `surface`) as the playlist screen already does (phone/online-playlist.png looks good); or extend the gradient to 60% of hero height, reaching `background` alpha 0.9, `maxLines = 2`, `overflow = Ellipsis`, and pad title with `WindowInsets.statusBars` so it never moves under the clock.
- **Effort:** S   **Depends on:** none
- **Done when:** the Arijit Singh album page shows the title on a flat surface, not touching art text or the status bar.

### UI-04 · Medium · Verified · Screens with no loading, empty or error state
- **Problem:** Charts is entirely blank (title bar only). Podcasts "Top Podcasts" shows 14 sp "Loading…" text with no skeleton and no error path. Library > Playlists shows the "Playlists" heading and nothing below it. Changelog shows a lone error with an empty chip row above it.
- **Evidence:** phone/charts_screen.png and tablet/charts_screen.png (blank), phone/home_row-pod_top_shows.png and tablet equivalent ("Loading…"), phone/library-playlists.png and tablet/library-playlists.png (heading, empty), phone/settings-changelog.png and tablet (error, `changelogscreen.kt:354` shows plain error text, no Retry). Brief says retry buttons were added in 27be409; Charts and Changelog were not visibly changed, check on main.
- **User impact:** the user cannot tell loading from broken from empty.
- **Fix:** one `ScreenState` composable: skeleton (shimmer 1.2 s, 12% white) while loading; `EmptyPlaceholder` with a CTA when empty; `ErrorPlaceholder` with message + "Retry" `FilledTonalButton` (48 dp high) on error. Apply to Charts, Top Podcasts, Library playlists and Changelog.
- **Effort:** M   **Depends on:** UI-05
- **Done when:** with airplane mode on, each of the four shows an error with Retry; with data pending, a skeleton.

### UI-05 · Medium · Verified · Four different empty-state treatments, some mislabelled
- **Problem:** (a) `EmptyPlaceholder` (64 dp note icon + text, centred at top third, EmptyPlaceholder.kt:21-35) for playlists; (b) plain centred text with no icon: "No disliked songs" (DislikedSongsScreen.kt:77); (c) plain top-left text: "No blocked artists"; (d) icon + title + body + button: Local songs and Recognition history. The auto playlists Liked, Downloaded, Cached, My top 50 and My bottom 50 all say "The playlist is empty" with the same music-note icon.
- **Evidence:** phone/auto_playlist-liked.png, auto_playlist-downloaded.png, cache_playlist-cached.png, bottom_playlist-50.png, top_playlist-50.png, disliked_songs.png, blocked_artists.png, local_songs.png; tablet equivalents.
- **User impact:** inconsistent feel, and "playlist is empty" on Liked gives no hint what to do ("Tap the heart on any song").
- **Fix:** one `EmptyState(icon 64 dp in 112 dp `surfaceContainerHigh` circle, title `titleMedium`, body `bodyMedium onSurfaceVariant`, optional action)` centred vertically (`Arrangement.Center`, not top third). Per-screen copy: Liked "No liked songs yet / Tap the heart on a song"; Downloaded "Nothing downloaded / Use the download button on a song"; Cached "Songs you play are cached here". Replace the five call sites (BottomPlaylistScreen.kt:259, LocalPlaylistScreen.kt:483, CachePlaylistScreen.kt:215, AutoPlaylistScreen.kt:335, TopPlaylistScreen.kt:263) plus DislikedSongsScreen.kt:77.
- **Effort:** S   **Depends on:** none
- **Done when:** all empty screens use the same component and Liked/Downloaded give a next step.

### UI-06 · Medium · Verified (size caveat) · Widgets clip their own controls and show broken placeholders
- **Problem:** Showcase widget: the control row (heart, prev, play, next, more) is cut in half at the bottom. Modern: title "No song playi" is cut by the album-art strip drawn over it. Square: "Tap to open Aria" is cut off under the title. Slim: both text lines show only "…" . Vinyl: title "Aria" only, no disc. Play buttons are cyan-blue (about #0B7FAB), not the app's lavender, so widgets look like another app.
- **Evidence:** widgets/AriaShowcaseWidgetReceiver.png, AriaModernWidgetReceiver.png, AriaSquareWidgetReceiver.png, AriaSlimWidgetReceiver.png, AriaVinylWidgetReceiver.png, PlaylistWidgetReceiver.png. Layout files: res/layout/widget_showcase_card.xml (art has `layout_height="0dp"` weighted, controls wrap_content below 16 sp + 13 sp text), res/xml/aria_showcase_widget_info.xml:3-8 (minHeight 220 dp, 4x4 target). Caveat: the capture harness picks its own widget size, the real launcher may give more room; but min sizes in the info XML (220 dp) produce the same clip.
- **User impact:** widgets, the app's home-screen face, look broken in the empty state, which is what a new user sees first.
- **Fix:** give the controls row a fixed 48 dp height and `layout_weight` only to the art (`layout_height="0dp" weight=1`, `minHeight 56dp`), raise `minHeight` to 250 dp in aria_showcase_widget_info.xml; in empty state show one line "Nothing playing" (`maxLines=1`, 13 sp) plus the app icon only. Tint play button from the theme primary where the widget host supports it, else lavender `#CBBEFF`.
- **Effort:** M   **Depends on:** none
- **Done when:** every widget renders unclipped at its minimum size on a 4x1/4x2/4x4 grid in the empty state.

### UI-07 · Medium · Verified/Code-read · Settings icon badges are a hard-coded rainbow; section headers inconsistent
- **Problem:** each settings row icon sits on a tile coloured from a fixed 8-colour palette (purple, pink, green, orange, blue, teal, red, violet), independent of theme. In monochrome, AMOLED, glass or dynamic themes this will clash, and the colours carry no meaning (Spotify purple, Discord purple, Jellyfin red...). Section headers: grey 12 sp caps on most pages but purple 14 sp "Theme Mode"/"Color Palette" on Theme & Colors, and "Customise Home" uses bold dark "Home rows".
- **Evidence:** Material3SettingsGroup.kt:112-115 (`SettingsBadgePalette`, 8 hex values), phone/settings-appearance-theme.png vs settings-appearance.png (header styles), settings-player.png (8 different badge hues in one list).
- **User impact:** visual noise; weakens hierarchy; incompatible with the wanted monochrome and glass-tinted themes.
- **Fix:** tile = `secondaryContainer` at 100%, icon `onSecondaryContainer`, same for all rows; keep colour only where it identifies a brand (Spotify/Discord/Last.fm logo). Single `SettingsSectionHeader` (`labelLarge`, 14 sp, 500 weight, `primary`) used on every page including ThemeScreen.kt.
- **Effort:** S   **Depends on:** none
- **Done when:** switching to monochrome shows no coloured tiles; every settings page has the same header style.

### UI-08 · Medium · Verified · Settings sliders are squeezed beside the title (owner already plans new sliders)
- **Problem:** the slider is a trailing 120 dp control inside the row, so the title wraps ("Spacing Between Art and Lyrics" on two lines) and the track is about 60 dp usable, thumb 20 dp. "History duration" has 14 stop dots and a bare "1" at the far right with no unit. Value text is in the description ("85%", "32 dp").
- **Evidence:** phone/ambient_settings.png, ambient_settings-2.png (tracks about 70 px wide), phone/settings-player-3.png (History duration), code AmbientSettingsScreen.kt:64-70 (`Modifier.width(120.dp)`), AriaControls.kt:80-101 (thin track styling). M3 slider spec puts a label above a full-width slider: https://m3.material.io/components/sliders/specs.
- **User impact:** hard to hit, hard to set an exact value.
- **Fix:** put the slider on its own line under the title, full row width, 48 dp touch height (thumb 20 dp, track 4 dp), value label right-aligned on the title line ("85 %", "32 dp", "1 day"). Reuse for all sliders in the planned rewrite.
- **Effort:** M   **Depends on:** none
- **Done when:** no slider is narrower than 200 dp on a 360 dp phone and every slider shows its value with a unit.

### UI-09 · Medium · Verified (targets: Suspected) · Customise Home rows carry three controls in about 100 dp
- **Problem:** each of 15+ rows has up chevron, down chevron and a switch; chevrons look about 20-24 dp, tightly packed; the first row's up arrow is disabled and drawn faint, and rows wrap their title on 2 lines ("Recommended For You (Playlists)").
- **Evidence:** phone/settings-appearance-home_layout-2.png, -3.png, home_layout.png; HomeLayoutScreen.kt:126-129 (`GlassIconButton` move up/down). Touch target min 48 dp: https://m3.material.io/foundations/designing/structure#bbf1acde-f8d2-4ae1-9d51-343e96c4905d and WCAG 2.5.8 24 px minimum https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html.
- **User impact:** mis-taps when reordering; long list is slow to scan.
- **Fix:** replace arrows by a drag handle (`Icons.Default.DragHandle`, 48 dp) with `Modifier.draggable` reorder (or long-press); keep up/down as accessibility actions (`customActions`). Group rows under "Music", "YouTube Music", "Spotify" headers.
- **Effort:** M   **Depends on:** none
- **Done when:** reorder works by drag on one 48 dp handle per row; no row has two icon buttons.

### UI-10 · Medium · Verified · "Add Spotify to Home" card: huge, blank logo, off-theme green
- **Problem:** the card takes about 45% of the first screen below the disc, with a 48 dp plain green circle (no Spotify logo, just `Box` with background), a full-width #1DB954 button, then "Not now". On Home it pushes real content ("Made for You") out of view; in the equalizer dialog capture and on tablet it also overlaps the top pill.
- **Evidence:** HomeScreen.kt:318-322 (empty `Box` with `Color(0xFF1DB954)`), 330-346; phone/home.png, home-3.png; tablet/home-with-mini-player.png (green button runs behind the nav pill).
- **User impact:** a nag card dominates the first screen of a signed-out user; blank green dot looks like a missing image.
- **Fix:** shrink to one 72 dp row: Spotify glyph (24 dp, from the existing `ic_spotify` drawable used in Settings) in the green circle, text, and a 40 dp "Connect" `FilledTonalButton`; "Not now" becomes a 24 dp close icon with 48 dp target at the top-right. Use `primary` for the button (not hard-coded green) except the logo tile.
- **Effort:** S   **Depends on:** none
- **Done when:** the card is at most 88 dp high and its circle shows the Spotify glyph.

### UI-11 · Medium · Verified (cause Suspected) · Player titles clipped at the left edge or hard-cut
- **Problem:** full player shows "ir Na Aisi Raat Aayegi" and "am, Arijit Singh, Amitabh Bl" (cut on the left); lyrics view shows "la Aisi Raat Aayegi"; mini player shows "All I Want for Chri:" with a hard cut and no ellipsis or fade.
- **Evidence:** phone/now-playing.png, phone/lyrics.png, tablet/lyrics.png, phone/mini-player-related captures (phone/blocked_artists.png etc. bottom mini player), MiniPlayer.kt:665-676 (14 sp title, `maxLines=1`, `Ellipsis`, `basicMarquee(iterations=1, initialDelayMillis=3000, velocity=30.dp)`). Likely the capture catches the marquee mid-scroll (3 s delay); but a left-clipped start also happens in the full player where the row is under a button group. Cannot confirm without a device.
- **User impact:** if real, the title the user wants to read is cut; at best, it scrolls once and then stays cut (iterations=1 leaves it offset).
- **Fix:** add `Modifier.basicMarquee(..., spacing = MarqueeSpacing(32.dp))` plus a 16 dp edge fade (`Modifier.fadingEdge`) and reset to start after the loop (`iterations = Int.MAX_VALUE` with `repeatDelayMillis`); in the full player cap the title width at (row width minus the 3 action buttons) so it never starts under them.
- **Effort:** S   **Depends on:** none
- **Done when:** title at rest begins at the left edge and a long title fades out at the right edge.

### UI-12 · Low · Verified · Library filter rows are crowded and ambiguous
- **Problem:** up to four stacked control rows (type chips, source segmented Aria/Spotify/YouTube, sort, grid/list toggle) before the first item; selected chip "Albums" is shown with an X, which reads as "remove"; the type chip row is cut at the right ("Podca", "Uploaded") without an edge fade.
- **Evidence:** phone/library.png, library-2.png, library-albums.png, library-songs.png.
- **User impact:** hard to see what is selected; scroll affordance missing.
- **Fix:** selected chip = filled `secondaryContainer` with a check (no X); move source Aria/Spotify/YouTube into one segmented row at 40 dp; add a 24 dp end fade to scrollable chip rows.
- **Effort:** S   **Depends on:** none
- **Done when:** no selected chip shows an X and cut chips fade.

### UI-13 · Low · Verified · Two different app logos
- **Problem:** Welcome and the update dialog use a purple rounded square with a waveform; About uses a purple circle with a music note; launcher options show the note.
- **Evidence:** phone/welcome.png, phone/update-available.png vs phone/settings-about.png and settings-appearance-app_icon.png.
- **Fix:** use the launcher foreground in all three (note: the name may change, so keep one drawable reference). 
- **Effort:** S   **Depends on:** none
- **Done when:** the same drawable is used on Welcome, About, update dialog.

### UI-14 · Low · Verified · Wrapped and error screens use off-palette accents
- **Problem:** Wrapped "Keep Listening" uses a bright teal button and label with no relation to the theme, and the empty state takes the whole screen; Update shows a 96 dp salmon "!" circle and "Can't check for updates" for a network miss.
- **Evidence:** phone/wrapped.png, phone/update.png, update-2.png.
- **Fix:** drive Wrapped accents from `tertiary`; error icon 48 dp `error` outline, not a filled 96 dp disc.
- **Effort:** S   **Depends on:** none
- **Done when:** both use theme tokens.

### UI-15 · Medium · Code-read · Reduced-motion is honoured only in Music Flow
- **Problem:** the system animator scale is checked in one screen (MusicFlowScreen.kt:141, 669) while the app has about 207 `spring(`/`tween(` calls, plus wavy sliders, rotating thumbnail, disc carousel, canvas.
- **Evidence:** `grep -rn "ANIMATOR_DURATION_SCALE"` finds only MusicFlowScreen.kt:669. https://developer.android.com/guide/topics/ui/accessibility/principles#animations and WCAG 2.3.3 https://www.w3.org/WAI/WCAG22/Understanding/animation-from-interactions.html.
- **User impact:** users with motion sensitivity turning animations off still get large motion.
- **Fix:** expose `LocalReduceMotion` from one `isReducedMotion()` (already written) at the theme root and use it to swap springs for `snap()` and disable rotating/disc/wavy effects.
- **Effort:** M   **Depends on:** none
- **Done when:** with "Remove animations" on, the disc carousel, rotating thumbnail and wavy slider are static.

### UI-16 · Low · Verified · Dense typography on tablet and in lists
- **Problem:** subtitles are `bodySmall` (12 sp), tablet shows the same 12 sp over 1200 dp wide rows (see UI-02), Commits subtitle about 11 sp, widget time labels 9 sp (widget_slim_strip.xml:89,97).
- **Fix:** subtitle `bodyMedium` 14/20 sp on width >= 600 dp; widget text min 11 sp.
- **Effort:** S   **Depends on:** UI-02
- **Done when:** nothing in app UI is below 11 sp.

## Needs a real device
1. Scroll an album page with a long title and a cover with lettering → title readable, not under the clock (UI-03).
2. Play a long-titled song and wait 5 s in mini and full player → title returns to the start, fades at right (UI-11).
3. Add all 7 widgets at minimum size, empty and playing → nothing clipped (UI-06).
4. Turn "Remove animations" on and open Home, player, Settings → motion stops (UI-15).
5. Fold/tablet at 800 dp width → settings in two panes (UI-02).
6. Glass theme with real blur over list content → confirm UI-01 fix still legible (glass not renderable in screenshots).

## Not checked
- Animation timing, haptics, Apple-style player transitions, glass blur, dynamic colour, light theme (all screenshots are dark): no device.
- Contrast numerically except settings subtitles (7.65:1): other roles own colour.
- RTL, large font scale, landscape phone: not in sheets.
- Changes in the last 3 commits (27be409 settings cleanup, e148d99, 948bed6): only verified by code reading where cited.

## Ideas (not defects)
- A shared design-token file (spacing 4/8/12/16/24, radii 12/16/22, elevation) to replace per-screen `dp` literals.
- Pill title style used by Home/Library/Podcasts only; consider using it everywhere, or nowhere.
- Skeleton shimmer for Account (already exists in account.png) as the standard loader.

## Disagreements
- None blocking. Note: the owner wants "pages inside settings" and "switches, sliders" changed; UI-07 to UI-09 should be done inside that rework rather than before it.

## Top 3 changes
1. UI-01 + UI-02: give floating chrome a surface/scrim and cap content width (one shared screen wrapper), then do tablet panes.
2. UI-04 + UI-05: one loading/empty/error component with CTA, apply to Charts, Top Podcasts, Library, auto-playlists, Changelog.
3. UI-07 + UI-08: neutral tokenised settings badges and header style, full-width labelled sliders, so the settings rework and new themes (monochrome, glass) look right.
