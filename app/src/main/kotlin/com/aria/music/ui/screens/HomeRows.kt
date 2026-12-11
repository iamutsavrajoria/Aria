package com.aria.music.ui.screens

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.material3.SnackbarHostState
import coil3.compose.AsyncImage
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.db.entities.Playlist
import com.aria.music.db.entities.Song
import com.aria.music.extensions.toMediaItem
import com.aria.music.models.MediaMetadata
import com.aria.music.models.toMediaMetadata
import com.aria.music.playback.queues.ListQueue
import com.aria.music.playback.queues.YouTubeQueue
import com.aria.music.ui.component.LocalMenuState
import com.aria.music.ui.component.SnapLazyRow
import com.aria.music.ui.menu.SongMenu
import com.aria.music.ui.menu.YouTubeAlbumMenu
import com.aria.music.ui.menu.YouTubeArtistMenu
import com.aria.music.ui.menu.YouTubePlaylistMenu
import com.aria.music.ui.menu.YouTubeSongMenu
import com.aria.music.viewmodels.HomeViewModel
import com.aria.music.viewmodels.SpotifyHomeRow
import com.aria.music.viewmodels.SpotifyHomeTile
import com.aria.music.viewmodels.SpotifyHomeViewModel
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YTItem
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** One tile of a Home row. Every row is built from these, so the page behind a row's arrow shows exactly the same items. */
data class HomeEntry(
  val key: String,
  val title: String,
  val subtitle: String? = null,
  val imageUrl: String? = null,
  val badge: String? = null,
  val onClick: () -> Unit,
  val onLongClick: (() -> Unit)? = null,
  val onPlay: (() -> Unit)? = null,
)

enum class HomeRowStyle {
  /** Two rows of song cards (Keep Listening, Discover New Songs). */
  Compact2,
  /** Three rows of cards (Community Playlists). */
  Compact3,
  /** Square covers with a play button on them. */
  SquarePlay,
  /** Bigger square covers (playlists). */
  Cover,
  /** Round artist pictures with a play button. */
  Circle,
  /** Rounded square pictures for artists you have not played yet. */
  Artist,
  /** Wide video cards. */
  Video,
}

data class HomeRowData(
  val id: String,
  val title: String,
  val subtitle: String? = null,
  val style: HomeRowStyle,
  val entries: List<HomeEntry>,
  val playAll: (() -> Unit)? = null,
  /** Entries on Home; the page behind the arrow shows [pageLimit]. */
  val homeLimit: Int = 10,
  val pageLimit: Int = 100,
)

fun NavController.openYtPlaylist(playlist: PlaylistItem) {
  when (val playlistId = playlist.id.removePrefix("VL")) {
    "LM" -> navigate("auto_playlist/liked")
    "SE" -> navigate("auto_playlist/downloaded")
    else -> navigate("online_playlist/$playlistId")
  }
}

private fun songMeta(s: Song) = s.toMediaMetadata()

private fun artistLine(item: SongItem) = item.artists.joinToString { it.name }

/** Builds all 14 Home rows (full lists, empty ones included) from the view models. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberHomeRows(
  navController: NavController,
  snackbarHostState: SnackbarHostState,
  viewModel: HomeViewModel,
  spotifyViewModel: SpotifyHomeViewModel,
): List<HomeRowData> {
  val playerConnection = LocalPlayerConnection.current
  val menuState = LocalMenuState.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val database = viewModel.database

  val quickPicks by viewModel.quickPicks.collectAsState()
  val homePage by viewModel.homePage.collectAsState()
  val topLocalSongs by viewModel.topLocalSongs.collectAsState()
  val topLocalArtists by viewModel.topLocalArtists.collectAsState()
  val localPlaylists by viewModel.localUserPlaylists.collectAsState()
  val accountPlaylists by viewModel.accountPlaylists.collectAsState()
  val dailyDiscover by viewModel.dailyDiscover.collectAsState()
  val discoverSongs by viewModel.discoverSongs.collectAsState()
  val discoverArtists by viewModel.discoverArtists.collectAsState()
  val recommendedPlaylists by viewModel.recommendedPlaylists.collectAsState()
  val communityPlaylists by viewModel.communityPlaylists.collectAsState()
  val musicVideos by viewModel.musicVideos.collectAsState()
  val learningDay by viewModel.learningDay.collectAsState()
  val spotifyRows by spotifyViewModel.rows.collectAsState()
  // Changes each time the app opens, so the random picks differ.
  val seed = remember { Random.nextLong() }

  return remember(
    quickPicks,
    homePage,
    topLocalSongs,
    topLocalArtists,
    localPlaylists,
    accountPlaylists,
    dailyDiscover,
    discoverSongs,
    discoverArtists,
    recommendedPlaylists,
    communityPlaylists,
    musicVideos,
    learningDay,
    spotifyRows,
    playerConnection,
  ) {
    val pc = playerConnection
    fun play(title: String, metas: List<MediaMetadata>, start: Int = 0) {
      if (metas.isEmpty()) return
      pc?.playQueue(ListQueue(title = title, items = metas.map { it.toMediaItem() }, startIndex = start))
    }
    fun playYt(item: SongItem) {
      pc?.playQueue(
        YouTubeQueue(item.endpoint ?: WatchEndpoint(videoId = item.id), item.toMediaMetadata()),
      )
    }
    fun ytMenu(item: YTItem) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      menuState.show {
        when (item) {
          is SongItem ->
            YouTubeSongMenu(song = item, navController = navController, onDismiss = menuState::dismiss)
          is AlbumItem ->
            YouTubeAlbumMenu(albumItem = item, navController = navController, onDismiss = menuState::dismiss)
          is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = menuState::dismiss)
          is PlaylistItem ->
            YouTubePlaylistMenu(playlist = item, coroutineScope = scope, onDismiss = menuState::dismiss)
        }
      }
    }
    fun localSongMenu(song: Song) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      menuState.show {
        SongMenu(originalSong = song, navController = navController, onDismiss = menuState::dismiss)
      }
    }
    fun cantPlay() {
      scope.launch { snackbarHostState.showSnackbar("Couldn't find a playable version of this song") }
    }
    fun playSpotify(title: String, tracks: List<com.aria.music.spotify.models.SpotifyTrack>, index: Int) {
      spotifyViewModel.playTracks(
        title = title,
        tracks = tracks,
        startIndex = index,
        onQueueReady = { pc?.playQueue(it) },
        onError = ::cantPlay,
      )
    }

    fun localSongEntries(title: String, songs: List<Song>): List<HomeEntry> =
      songs.mapIndexed { i, s ->
        HomeEntry(
          key = "s_" + s.id,
          title = s.song.title,
          subtitle = s.artists.joinToString { it.name },
          imageUrl = s.song.thumbnailUrl,
          onClick = { play(title, songs.map(::songMeta), i) },
          onLongClick = { localSongMenu(s) },
          onPlay = { play(title, songs.map(::songMeta), i) },
        )
      }

    fun ytSongEntries(title: String, songs: List<SongItem>, sub: (SongItem) -> String? = ::artistLine) =
      songs.map { s ->
        HomeEntry(
          key = "y_" + s.id,
          title = s.title,
          subtitle = sub(s),
          imageUrl = s.thumbnail,
          onClick = { playYt(s) },
          onLongClick = { ytMenu(s) },
          onPlay = { playYt(s) },
        )
      }

    fun spotifyTileEntry(tile: SpotifyHomeTile, tracks: List<com.aria.music.spotify.models.SpotifyTrack>, title: String): HomeEntry {
      val open: () -> Unit =
        when (tile) {
          is SpotifyHomeTile.Track -> {
            { playSpotify(title, tracks, tracks.indexOfFirst { it.id == tile.track.id }.coerceAtLeast(0)) }
          }
          is SpotifyHomeTile.Playlist -> {
            {
              navController.navigate(
                "spotify_playlist/${tile.id}?title=${Uri.encode(tile.title)}&cover=${Uri.encode(tile.imageUrl.orEmpty())}",
              )
            }
          }
          is SpotifyHomeTile.Album -> {
            {
              spotifyViewModel.openAlbum(
                tile.title,
                tile.artistName,
                onFound = { navController.navigate("album/$it") },
                onError = { scope.launch { snackbarHostState.showSnackbar("Couldn't find this album") } },
              )
            }
          }
          is SpotifyHomeTile.Artist -> {
            {
              spotifyViewModel.openArtist(
                tile.title,
                onFound = { navController.navigate("artist/$it") },
                onError = { scope.launch { snackbarHostState.showSnackbar("Couldn't find this artist") } },
              )
            }
          }
        }
      return HomeEntry(
        key = tile.key,
        title = tile.title,
        subtitle = tile.subtitle,
        imageUrl = tile.imageUrl,
        onClick = open,
        onPlay = if (tile is SpotifyHomeTile.Track) open else null,
      )
    }

    val spotifyConnected = spotifyRows.isNotEmpty()
    fun spotifyKind(kind: SpotifyHomeRow.Kind) =
      spotifyRows.filter { it.kind == kind }.flatMap { it.tiles }

    // 2. Keep Listening: what you played last (Aria), or YouTube Music's own quick picks.
    val keepLocal = quickPicks.orEmpty()
    val keepEntries =
      if (keepLocal.isNotEmpty()) localSongEntries("Keep Listening", keepLocal)
      else {
        val sec =
          homePage?.sections.orEmpty().firstOrNull {
            "quick picks" in it.title.lowercase() || "keep listening" in it.title.lowercase() ||
              "listen again" in it.title.lowercase()
          }
        ytSongEntries("Keep Listening", sec?.items.orEmpty().filterIsInstance<SongItem>())
      }

    // 3. Top Tracks: Aria's own plays; connected Spotify fills in while Aria is still learning.
    val spotifyTopTiles = spotifyKind(SpotifyHomeRow.Kind.TOP_TRACKS).filterIsInstance<SpotifyHomeTile.Track>()
    val spotifyTopTracks = spotifyTopTiles.map { it.track }
    val learning = learningDay <= 7
    val topLocalEntries = localSongEntries("Top Tracks", topLocalSongs)
    val seenTitles = HashSet<String>()
    val topEntries = buildList {
      val ariaPart = if (learning) emptyList() else topLocalEntries
      ariaPart.forEach { if (seenTitles.add(it.title.trim().lowercase())) add(it) }
      spotifyTopTiles.forEach { tile ->
        if (seenTitles.add(tile.title.trim().lowercase())) {
          add(spotifyTileEntry(tile, spotifyTopTracks, "Top Tracks"))
        }
      }
      if (learning) topLocalEntries.forEach { if (seenTitles.add(it.title.trim().lowercase())) add(it) }
    }

    // 4. Top Artists
    fun playArtist(id: String, name: String) {
      scope.launch {
        val songs = database.mostPlayedSongsByArtist(id, 0L, Long.MAX_VALUE).first().take(30)
        if (songs.isNotEmpty()) play(name, songs.map(::songMeta)) else navController.navigate("artist/$id")
      }
    }
    val seenArtists = HashSet<String>()
    val localArtistEntries =
      topLocalArtists.map { a ->
        HomeEntry(
          key = "ar_" + a.id,
          title = a.title,
          imageUrl = a.thumbnailUrl,
          onClick = { navController.navigate("artist/${a.id}") },
          onPlay = { playArtist(a.id, a.title) },
        )
      }
    val spotifyArtistEntries =
      spotifyKind(SpotifyHomeRow.Kind.TOP_ARTISTS).filterIsInstance<SpotifyHomeTile.Artist>().map { t ->
        spotifyTileEntry(t, emptyList(), "").copy(
          onPlay = {
            spotifyViewModel.openArtist(
              t.title,
              onFound = { navController.navigate("artist/$it") },
              onError = {},
            )
          },
        )
      }
    // Spotify's picture wins when the same artist is in both.
    val spotifyImages = spotifyArtistEntries.associate { it.title.trim().lowercase() to it.imageUrl }
    val topArtists = buildList {
      val first = if (learning && spotifyArtistEntries.isNotEmpty()) spotifyArtistEntries else localArtistEntries
      val second = if (first === localArtistEntries) spotifyArtistEntries else localArtistEntries
      (first + second).forEach {
        if (seenArtists.add(it.title.trim().lowercase())) {
          add(it.copy(imageUrl = spotifyImages[it.title.trim().lowercase()] ?: it.imageUrl))
        }
      }
    }

    // 5. Your Playlists: only ones you made, in Aria, YouTube Music and Spotify. 5 newest, 5 random.
    val localEntries =
      localPlaylists.map { p: Playlist ->
        HomeEntry(
          key = "pl_" + p.id,
          title = p.playlist.name,
          subtitle = "${p.songCount} songs",
          imageUrl = p.playlist.thumbnailUrl ?: p.songThumbnails.firstOrNull { it != null },
          onClick = { navController.navigate("local_playlist/${p.id}") },
        )
      }
    val ytMineEntries =
      accountPlaylists.orEmpty().filterNot { it.id == "LM" || it.id == "SE" }.map { p ->
        HomeEntry(
          key = "ypl_" + p.id,
          title = p.title,
          subtitle = p.songCountText,
          imageUrl = p.thumbnail,
          onClick = { navController.openYtPlaylist(p) },
          onLongClick = { ytMenu(p) },
        )
      }
    val spotifyMineEntries =
      spotifyKind(SpotifyHomeRow.Kind.PLAYLISTS).filterIsInstance<SpotifyHomeTile.Playlist>().map {
        spotifyTileEntry(it, emptyList(), it.title)
      }
    val pools = listOf(localEntries, ytMineEntries, spotifyMineEntries)
    val recent = mutableListOf<HomeEntry>()
    run {
      var i = 0
      while (recent.size < 5 && pools.any { i < it.size }) {
        pools.forEach { p -> if (recent.size < 5) p.getOrNull(i)?.let { recent.add(it) } }
        i++
      }
    }
    val allMine = pools.flatten()
    val yourPlaylists =
      recent + allMine.filterNot { it in recent }.shuffled(Random(seed)).take(5)

    // 6. Made For You (Spotify): Spotify's own made-for-you playlists.
    val spotifyMfy =
      spotifyRows
        .filter { row ->
          val t = row.title.lowercase()
          row.kind == SpotifyHomeRow.Kind.FEED &&
            ("mix" in t || "made for" in t || "daily" in t || "discover" in t || "radar" in t || "weekly" in t)
        }
        .flatMap { it.tiles }
        .filterIsInstance<SpotifyHomeTile.Playlist>()
        .distinctBy { it.id }
        .map { spotifyTileEntry(it, emptyList(), it.title) }

    // 7. Made For You (YouTube Music): "Mixed for you"; never Liked Music or Episodes.
    val ytMfy =
      homePage?.sections.orEmpty()
        .filter { sec ->
          val t = sec.title.lowercase()
          "mix" in t || "made for" in t || "radio" in t || "station" in t
        }
        .flatMap { it.items }
        .filterIsInstance<PlaylistItem>()
        .filterNot { it.id == "LM" || it.id == "SE" || it.isPodcast }
        .distinctBy { it.id }
        .map { p ->
          HomeEntry(
            key = "mfy_" + p.id,
            title = p.title,
            subtitle = p.author?.name,
            imageUrl = p.thumbnail,
            onClick = { navController.openYtPlaylist(p) },
            onLongClick = { ytMenu(p) },
          )
        }

    // 8. Recommended Songs: YouTube and Spotify picks taking turns.
    val ytRec = dailyDiscover.orEmpty().map { it.recommendation }.filterIsInstance<SongItem>().distinctBy { it.id }
    val spotifyRecTiles =
      spotifyKind(SpotifyHomeRow.Kind.RECOMMENDED).filterIsInstance<SpotifyHomeTile.Track>()
    val spotifyRecTracks = spotifyRecTiles.map { it.track }
    val recSongs = buildList {
      val a = ytSongEntries("Recommended Songs", ytRec)
      val b = spotifyRecTiles.map { spotifyTileEntry(it, spotifyRecTracks, "Recommended Songs") }
      for (i in 0 until maxOf(a.size, b.size)) {
        a.getOrNull(i)?.let { add(it) }
        b.getOrNull(i)?.let { add(it) }
      }
    }

    // 9. Recommended Playlists
    fun ytPlaylistEntry(p: PlaylistItem, sub: String?) =
      HomeEntry(
        key = "rp_" + p.id,
        title = p.title,
        subtitle = sub,
        imageUrl = p.thumbnail,
        onClick = { navController.openYtPlaylist(p) },
        onLongClick = { ytMenu(p) },
      )
    val recPlaylists = recommendedPlaylists.map { ytPlaylistEntry(it, it.author?.name ?: it.songCountText) }

    // 10. Discover New Songs
    val discSongs = ytSongEntries("Discover New Songs", discoverSongs)

    // 11. Discover New Artists
    val discArtists =
      discoverArtists.map { a ->
        HomeEntry(
          key = "da_" + a.id,
          title = a.title,
          subtitle = "Artist",
          imageUrl = a.thumbnail,
          onClick = { navController.navigate("artist/${a.id}") },
          onLongClick = { ytMenu(a) },
        )
      }

    // 12. New Releases: Spotify's from artists you like and YouTube Music's.
    val ytNew =
      homePage?.sections.orEmpty()
        .filter { sec ->
          val t = sec.title.lowercase()
          "new release" in t || "new this" in t || "just in" in t || "new album" in t
        }
        .flatMap { it.items }
        .filterIsInstance<AlbumItem>()
        .distinctBy { it.id }
        .map { a ->
          HomeEntry(
            key = "nr_" + a.id,
            title = a.title,
            subtitle = (if (a.year != null) "Album • " else "Album • ") + a.artists.orEmpty().joinToString { it.name },
            imageUrl = a.thumbnail,
            onClick = { navController.navigate("album/${a.browseId}") },
            onLongClick = { ytMenu(a) },
          )
        }
    val spNew =
      spotifyKind(SpotifyHomeRow.Kind.NEW_RELEASES).filterIsInstance<SpotifyHomeTile.Album>().map {
        spotifyTileEntry(it, emptyList(), it.title).copy(subtitle = "Album • ${it.artistName}")
      }
    val newReleases = buildList {
      for (i in 0 until maxOf(spNew.size, ytNew.size)) {
        spNew.getOrNull(i)?.let { add(it) }
        ytNew.getOrNull(i)?.let { add(it) }
      }
    }

    // 13. Community Playlists
    val community =
      communityPlaylists.orEmpty().map { c ->
        val p = c.playlist
        ytPlaylistEntry(p, listOfNotNull(p.author?.name?.let { "by $it" }, p.songCountText).joinToString(" • "))
      }

    // 14. Music Videos
    val videos =
      musicVideos.map { v ->
        HomeEntry(
          key = "mv_" + v.id,
          title = v.title,
          subtitle = artistLine(v),
          imageUrl = v.thumbnail,
          badge = v.duration?.takeIf { it > 0 }?.let { "%d:%02d".format(it / 60, it % 60) },
          onClick = { playYt(v) },
          onLongClick = { ytMenu(v) },
          onPlay = { playYt(v) },
        )
      }

    fun songsPlayAll(title: String, songs: List<Song>) = { play(title, songs.map(::songMeta)) }
    fun ytPlayAll(title: String, songs: List<SongItem>) = { play(title, songs.map { it.toMediaMetadata() }) }

    listOf(
      HomeRowData(
        "keep_listening", "Keep Listening", null, HomeRowStyle.Compact2, keepEntries,
        playAll = if (keepLocal.isNotEmpty()) songsPlayAll("Keep Listening", keepLocal) else null,
        homeLimit = 12,
      ),
      HomeRowData(
        "top_tracks", "Your top tracks", null, HomeRowStyle.SquarePlay, topEntries,
        playAll = {
          if (!learning && topLocalSongs.isNotEmpty()) play("Top Tracks", topLocalSongs.map(::songMeta))
          else if (spotifyTopTracks.isNotEmpty()) playSpotify("Top Tracks", spotifyTopTracks, 0)
          else if (topLocalSongs.isNotEmpty()) play("Top Tracks", topLocalSongs.map(::songMeta))
        },
        homeLimit = 25, pageLimit = 50,
      ),
      HomeRowData("top_artists", "Your Top Artists", null, HomeRowStyle.Circle, topArtists, homeLimit = 15, pageLimit = 30),
      HomeRowData("your_playlists", "Your Playlists", null, HomeRowStyle.SquarePlay, yourPlaylists, homeLimit = 10),
      HomeRowData("mfy_spotify", "Made for You (Spotify)", null, HomeRowStyle.Cover,
        spotifyMfy.shuffled(Random(seed)), homeLimit = 10),
      HomeRowData("mfy_youtube", "Made for You (Youtube Music)", null, HomeRowStyle.Cover,
        ytMfy.shuffled(Random(seed)), homeLimit = 10),
      HomeRowData("rec_songs", "Recommended Songs", null, HomeRowStyle.SquarePlay, recSongs,
        playAll = {
          if (ytRec.isNotEmpty()) play("Recommended Songs", ytRec.map { it.toMediaMetadata() })
          else if (spotifyRecTracks.isNotEmpty()) playSpotify("Recommended Songs", spotifyRecTracks, 0)
        }, homeLimit = 15),
      HomeRowData("rec_playlists", "Recommended Playlists", null, HomeRowStyle.Cover, recPlaylists, homeLimit = 10),
      HomeRowData("discover_songs", "Discover New Songs", "Songs you have never played", HomeRowStyle.Compact2,
        discSongs, playAll = ytPlayAll("Discover New Songs", discoverSongs), homeLimit = 12),
      HomeRowData("discover_artists", "Discover New Artists", null, HomeRowStyle.Artist, discArtists, homeLimit = 10),
      HomeRowData("new_releases", "New Releases", null, HomeRowStyle.SquarePlay, newReleases, homeLimit = 15),
      HomeRowData("community", "Community Playlists", null, HomeRowStyle.Compact3, community, homeLimit = 6),
      HomeRowData("music_videos", "Music Videos", null, HomeRowStyle.Video, videos, homeLimit = 10),
    )
  }
}

// ---- UI ----

@Composable
fun HomeRowTitle(
  title: String,
  subtitle: String?,
  onPlayAll: (() -> Unit)?,
  onSeeMore: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      subtitle?.let {
        Text(
          text = it,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    onPlayAll?.let { RoundTitleButton(R.drawable.play, "Play all", it) }
    onSeeMore?.let { RoundTitleButton(R.drawable.arrow_forward, "See more", it) }
  }
}

@Composable
private fun RoundTitleButton(icon: Int, description: String, onClick: () -> Unit) {
  FilledIconButton(
    onClick = onClick,
    colors =
      IconButtonDefaults.filledIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    modifier = Modifier.size(36.dp),
  ) {
    Icon(painterResource(icon), contentDescription = description, modifier = Modifier.size(20.dp))
  }
}

/** A cover with a title under it. [circle] for artists; [play] draws the play button on it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeTile(
  entry: HomeEntry,
  size: Dp,
  circle: Boolean = false,
  rounded: Dp = 12.dp,
  modifier: Modifier = Modifier,
) {
  val shape = if (circle) CircleShape else RoundedCornerShape(rounded)
  Column(
    horizontalAlignment = if (circle) Alignment.CenterHorizontally else Alignment.Start,
    modifier =
      modifier
        .width(size + 16.dp)
        .clip(RoundedCornerShape(12.dp))
        .combinedClickable(onClick = entry.onClick, onLongClick = entry.onLongClick)
        .padding(8.dp),
  ) {
    Box(modifier = Modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
      AsyncImage(
        model = entry.imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      if (entry.onPlay != null) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.align(if (circle) Alignment.BottomEnd else Alignment.Center)
              .padding(if (circle) 2.dp else 0.dp)
              .size(if (circle) 32.dp else 36.dp)
              .clip(CircleShape)
              .background(
                if (circle) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.55f),
              )
              .clickable(onClick = entry.onPlay),
        ) {
          Icon(
            painter = painterResource(R.drawable.play),
            contentDescription = "Play",
            tint = if (circle) MaterialTheme.colorScheme.onPrimary else Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = entry.title,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      maxLines = if (circle) 1 else 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = if (circle) TextAlign.Center else TextAlign.Start,
      modifier = Modifier.fillMaxWidth(),
    )
    entry.subtitle?.let {
      Text(
        text = it,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

/** A small card: picture on the left, title and artist beside it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeCompactItem(entry: HomeEntry, width: Dp, modifier: Modifier = Modifier) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      modifier
        .width(width)
        .height(56.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .combinedClickable(onClick = entry.onClick, onLongClick = entry.onLongClick),
  ) {
    AsyncImage(
      model = entry.imageUrl,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
      Text(
        text = entry.title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      entry.subtitle?.let {
        Text(
          text = it,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeVideoTile(entry: HomeEntry, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier
        .width(248.dp)
        .clip(RoundedCornerShape(12.dp))
        .combinedClickable(onClick = entry.onClick, onLongClick = entry.onLongClick)
        .padding(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .aspectRatio(16f / 9f)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
      AsyncImage(
        model = entry.imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.align(Alignment.Center).size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
      ) {
        Icon(painterResource(R.drawable.play), null, tint = Color.White, modifier = Modifier.size(22.dp))
      }
      entry.badge?.let {
        Text(
          text = it,
          color = Color.White,
          style = MaterialTheme.typography.labelSmall,
          modifier =
            Modifier.align(Alignment.BottomEnd)
              .padding(8.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(Color.Black.copy(alpha = 0.65f))
              .padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    entry.subtitle?.let {
      Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

/** The scrolling body of one row, in the look [HomeRowData.style] asks for. */
@Composable
fun HomeRowBody(row: HomeRowData, entries: List<HomeEntry>, modifier: Modifier = Modifier) {
  val pad = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues()
  when (row.style) {
    HomeRowStyle.Compact2, HomeRowStyle.Compact3 -> {
      val rows = if (row.style == HomeRowStyle.Compact2) 2 else 3
      val width = if (row.style == HomeRowStyle.Compact2) 260.dp else 300.dp
      LazyHorizontalGrid(
        rows = GridCells.Fixed(rows),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().height((56 * rows + 8 * (rows - 1)).dp),
      ) {
        gridItems(entries, key = { it.key }) { HomeCompactItem(it, width) }
      }
    }
    HomeRowStyle.Video ->
      SnapLazyRow(contentPadding = pad, modifier = modifier) {
        items(entries, key = { it.key }) { HomeVideoTile(it) }
      }
    else ->
      SnapLazyRow(contentPadding = pad, modifier = modifier) {
        items(entries, key = { it.key }) {
          when (row.style) {
            HomeRowStyle.Circle -> HomeTile(it, 112.dp, circle = true)
            HomeRowStyle.Cover -> HomeTile(it, 148.dp)
            HomeRowStyle.Artist -> HomeTile(it, 112.dp, rounded = 20.dp)
            else -> HomeTile(it, 112.dp)
          }
        }
      }
  }
}
