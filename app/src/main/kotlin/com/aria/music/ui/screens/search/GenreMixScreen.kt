package com.aria.music.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.async
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.extensions.toMediaItem
import com.aria.music.spotify.Spotify
import com.aria.music.spotify.models.SpotifyTrack
import com.aria.music.ui.component.glassCard
import com.aria.music.viewmodels.SpotifyHomeViewModel
import com.music.innertube.YouTube
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import java.net.URLEncoder

private val SpotifyGreen = Color(0xFF1DB954)
private val YouTubeRed = Color(0xFFFF4E45)

private class GenreCached(
  val ytSongs: List<SongItem>,
  val spSongs: List<SpotifyTrack>,
  val playlists: List<GenrePlaylist>,
)

/** Last result of each genre page, kept while the app runs so a revisit shows it straight away. */
private val genreCache = java.util.concurrent.ConcurrentHashMap<String, GenreCached>()

private class GenrePlaylist(
  val id: String,
  val name: String,
  val cover: String?,
  val spotify: Boolean,
)

/**
 * A genre page that shows both sources. Songs come from YouTube Music's own genre playlists (they
 * are curated by genre, so they fit); Spotify contributes playlists and the songs of a playlist
 * whose name matches the genre. A different random pick is made on every visit.
 */
@Composable
fun GenreMixScreen(
  navController: NavController,
  title: String,
  query: String,
  youtubeRoute: String,
  src: String = "both",
  category: String = "",
  spotifyViewModel: SpotifyHomeViewModel = hiltViewModel(),
) {
  val playerConnection = LocalPlayerConnection.current ?: return
  val cacheKey = "$src|$query"
  val cached = remember(cacheKey) { genreCache[cacheKey] }
  var ytSongs by remember { mutableStateOf(cached?.ytSongs.orEmpty()) }
  var spSongs by remember { mutableStateOf(cached?.spSongs.orEmpty()) }
  var playlists by remember { mutableStateOf(cached?.playlists.orEmpty()) }
  var loading by remember { mutableStateOf(cached == null) }
  var reloadKey by remember { mutableStateOf(0) }
  val source = if (src == "spotify") "spotify" else "all"
  var showAllLists by remember { mutableStateOf(false) }
  var showAll by remember { mutableStateOf(false) }

  LaunchedEffect(loading) {
    if (!loading && (ytSongs.isNotEmpty() || playlists.isNotEmpty())) {
      genreCache[cacheKey] = GenreCached(ytSongs, spSongs, playlists)
    }
  }

  LaunchedEffect(query, reloadKey) {
   if (ytSongs.isEmpty() && spSongs.isEmpty() && playlists.isEmpty()) loading = true
   try {
    val words =
      title.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }
        .ifEmpty { listOf(title.lowercase()) }
    fun matches(name: String) = words.any { name.lowercase().contains(it) }

    if (src == "spotify") {
      // Spotify genres are a plain playlist grid, like the YouTube Music ones. Both lookups run
      // at the same time and no tracks are fetched, so the page opens in one round trip.
      val (r0, cat0) =
        kotlinx.coroutines.coroutineScope {
          val a = async { Spotify.search(query, types = listOf("playlist"), limit = 30, offset = 0).getOrNull() }
          val b =
            async {
              if (category.isNotBlank()) Spotify.categoryPlaylists(category, 40).getOrNull().orEmpty()
              else emptyList()
            }
          a.await() to b.await()
        }
      val found =
        (cat0.ifEmpty { r0?.playlists?.items.orEmpty() })
          .filter { it.id.isNotBlank() }
          .distinctBy { it.id }
      playlists = found.map { GenrePlaylist(it.id, it.name, it.images.firstOrNull()?.url, true) }
      loading = false
      return@LaunchedEffect
    }
    var ytLists = emptyList<GenrePlaylist>()
    if (src != "spotify") {
    val featured =
      YouTube.search("$title music", YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST)
        .getOrNull()?.items.orEmpty().filterIsInstance<PlaylistItem>()
    val ytOnGenre = featured.filter { matches(it.title) }.ifEmpty { featured }
    val pool = mutableListOf<SongItem>()
    for (p in ytOnGenre.shuffled().take(4)) {
      YouTube.playlist(p.id).getOrNull()?.songs?.let { pool.addAll(it) }
    }
    if (pool.size < 15) {
      val extra = listOf("best", "new", "top", "latest").random()
      YouTube.search("$extra $title songs", YouTube.SearchFilter.FILTER_SONG)
        .getOrNull()?.items.orEmpty().filterIsInstance<SongItem>().let { pool.addAll(it) }
    }
    ytSongs = pool.distinctBy { it.id }.shuffled().take(50)
    ytLists =
      ytOnGenre.shuffled().take(6).map { GenrePlaylist(it.id, it.title, it.thumbnail, false) }
    playlists = ytLists.distinctBy { it.id }
    loading = false

    }
    val r =
      Spotify.search(query, types = listOf("playlist"), limit = 20, offset = (0..20).random())
        .getOrNull()
    // Trial: the official category playlists, as the Spotify app shows them. Falls back to search.
    val catLists =
      if (category.isNotBlank()) Spotify.categoryPlaylists(category, 30).getOrNull().orEmpty()
      else emptyList()
    val spLists =
      (if (catLists.isNotEmpty()) catLists
        else
          r?.playlists?.items.orEmpty()
            .filter { it.id.isNotBlank() && matches(it.name) }
            .let { f ->
              if (src == "spotify")
                f.ifEmpty { r?.playlists?.items.orEmpty().filter { it.id.isNotBlank() } }
              else f
            })
        .shuffled()
        .take(if (src == "spotify") 12 else 6)
    playlists =
      (spLists.map { GenrePlaylist(it.id, it.name, it.images.firstOrNull()?.url, true) } + ytLists)
        .let { all ->
          // Interleave so both services show up near the start.
          val a = all.filter { it.spotify }
          val b = all.filter { !it.spotify }
          (0 until maxOf(a.size, b.size)).flatMap { listOfNotNull(a.getOrNull(it), b.getOrNull(it)) }.distinctBy { (if (it.spotify) "s" else "y") + it.id }
        }
    loading = false
    spLists.take(if (src == "spotify") 3 else 1).forEach { p ->
      val total = p.tracks?.total ?: 0
      val off = if (total > 40) (0..(total - 30)).random() else 0
      spSongs =
        (spSongs +
            Spotify.playlistTracks(p.id, limit = 30, offset = off).getOrNull()?.items.orEmpty()
              .mapNotNull { it.track?.takeIf { t -> t.id.isNotBlank() && !t.isLocal } })
          .distinctBy { it.id }
          .shuffled()
          .take(if (src == "spotify") 50 else 15)
    }
   } catch (e: kotlin.coroutines.cancellation.CancellationException) {
    throw e
   } catch (e: Exception) {
    loading = false
   }
  }

  val shownPlaylists =
    playlists.filter {
      source == "all" || (source == "spotify" && it.spotify) || (source == "youtube" && !it.spotify)
    }
  val showYt = source != "spotify"
  val showSp = source != "youtube"
  val rows: List<Pair<Boolean, Int>> =
    (if (showYt) ytSongs.indices.map { false to it } else emptyList()) +
      (if (showSp) spSongs.indices.map { true to it } else emptyList())
  val visibleRows = if (showAll) rows.take(50) else rows.take(10)

  fun playYt(index: Int, shuffle: Boolean) {
    val list = if (shuffle) ytSongs.shuffled() else ytSongs
    if (list.isEmpty()) return
    playerConnection.playQueue(
      com.aria.music.playback.queues.ListQueue(
        title = title,
        items = list.map { it.toMediaItem() },
        startIndex = if (shuffle) 0 else index,
      ),
    )
  }
  fun playSp(index: Int, shuffle: Boolean) {
    val list = if (shuffle) spSongs.shuffled() else spSongs
    if (list.isEmpty()) return
    spotifyViewModel.playTracks(
      title = title,
      tracks = list,
      startIndex = if (shuffle) 0 else index,
      onQueueReady = { playerConnection.playQueue(it) },
      onError = {},
    )
  }
  val playAll: (Boolean) -> Unit = { shuffle ->
    if (showYt && ytSongs.isNotEmpty()) playYt(0, shuffle) else playSp(0, shuffle)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
  ) {
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp),
      ) {
        androidx.compose.material3.IconButton(
          onClick = { navController.navigateUp() },
          modifier =
            Modifier.padding(horizontal = 8.dp)
              .size(48.dp)
              .glassCard(CircleShape),
        ) {
          androidx.compose.material3.Icon(
            painter = androidx.compose.ui.res.painterResource(R.drawable.arrow_back),
            contentDescription = "Back",
          )
        }
        Column(Modifier.padding(start = 4.dp)) {
          Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
          Text(
            if (src == "spotify") "Genre · Spotify" else "Genre · Spotify and YouTube Music",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    if (src != "spotify") item {
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
      ) {
        listOf("Play" to false, "Shuffle" to true).forEach { (label, shuf) ->
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.weight(1f)
                .height(52.dp)
                .glassCard(RoundedCornerShape(26.dp), MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(enabled = rows.isNotEmpty()) { playAll(shuf) },
          ) {
            Text(
              label,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (rows.isNotEmpty()) 1f else 0.4f),
            )
          }
        }
      }
    }
    if (loading) {
      item {
        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
          com.aria.music.ui.component.AriaSpinner()
        }
      }
    }
    if (rows.isNotEmpty()) {
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 4.dp),
        ) {
          Text(
            "Songs",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
          )
          if (rows.size > 10) {
            TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Show less" else "See all ${minOf(rows.size, 50)}") }
          }
        }
      }
    }
    itemsIndexed(visibleRows) { _, (isSpotify, i) ->
      val title2: String
      val artist: String
      val thumb: String?
      if (isSpotify) {
        val t = spSongs[i]
        title2 = t.name
        artist = t.artists.joinToString { it.name }
        thumb = t.album?.images?.firstOrNull()?.url
      } else {
        val t = ytSongs[i]
        title2 = t.title
        artist = t.artists.joinToString { it.name }
        thumb = t.thumbnail
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.fillMaxWidth()
            .clickable { if (isSpotify) playSp(i, false) else playYt(i, false) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        AsyncImage(
          model = thumb,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(56.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
          Text(title2, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              artist,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier,
            )
          }
        }
      }
    }
    if (src == "spotify") {
      items(shownPlaylists.chunked(2)) { pair ->
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          pair.forEach { p ->
            Column(
              Modifier.weight(1f).clickable {
                navController.navigate(
                  "spotify_playlist/${p.id}?title=${URLEncoder.encode(p.name, "UTF-8")}&cover=${URLEncoder.encode(p.cover.orEmpty(), "UTF-8")}",
                )
              },
            ) {
              AsyncImage(
                model = p.cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
              )
              Text(
                p.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
              )
            }
          }
          if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
      }
    } else if (shownPlaylists.isNotEmpty()) {
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        ) {
          Text(
            "Playlists",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
          )
          if (shownPlaylists.size > 3) {
            TextButton(onClick = { showAllLists = !showAllLists }) {
              Text(if (showAllLists) "Show less" else "See all")
            }
          }
        }
      }
      if (showAllLists) {
        items(shownPlaylists, key = { "all_" + (if (it.spotify) "s" else "y") + it.id }) { p ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
              Modifier.fillMaxWidth()
                .clickable {
                  if (p.spotify) {
                    navController.navigate(
                      "spotify_playlist/${p.id}?title=${URLEncoder.encode(p.name, "UTF-8")}&cover=${URLEncoder.encode(p.cover.orEmpty(), "UTF-8")}",
                    )
                  } else navController.navigate("online_playlist/${p.id}")
                }
                .padding(horizontal = 16.dp, vertical = 8.dp),
          ) {
            AsyncImage(
              model = p.cover,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(56.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Text(
              p.name,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = 14.dp),
            )
          }
        }
      } else item {
        com.aria.music.ui.component.SnapLazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(shownPlaylists, key = { (if (it.spotify) "s" else "y") + it.id }) { p ->
            Column(
              Modifier.width(150.dp).clickable {
                if (p.spotify) {
                  navController.navigate(
                    "spotify_playlist/${p.id}?title=${URLEncoder.encode(p.name, "UTF-8")}&cover=${URLEncoder.encode(p.cover.orEmpty(), "UTF-8")}",
                  )
                } else navController.navigate("online_playlist/${p.id}")
              },
            ) {
              Box {
                AsyncImage(
                  model = p.cover,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.size(150.dp)
                      .clip(RoundedCornerShape(20.dp))
                      .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
              }
              Text(
                p.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
              )
              Text(
                if (src == "spotify") "Playlist" else if (p.spotify) "Spotify" else "YouTube Music",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
    if (!loading && rows.isEmpty() && shownPlaylists.isEmpty()) {
      item {
        Text(
          "Couldn't load this genre. Check your connection and try again.",
          modifier = Modifier.padding(16.dp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      item {
        androidx.compose.material3.Button(
          onClick = { reloadKey++ },
          modifier = Modifier.padding(horizontal = 16.dp),
        ) {
          Text("Retry")
        }
      }
    }
    item { Spacer(Modifier.height(120.dp)) }
  }
}
