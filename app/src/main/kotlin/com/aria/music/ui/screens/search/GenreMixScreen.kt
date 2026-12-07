package com.aria.music.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.LocalPlayerConnection
import com.aria.music.extensions.toMediaItem
import com.aria.music.spotify.Spotify
import com.aria.music.spotify.models.SpotifyPlaylist
import com.aria.music.spotify.models.SpotifyTrack
import com.aria.music.viewmodels.SpotifyHomeViewModel
import java.net.URLEncoder

/**
 * A genre page that shows both sources: Spotify songs and playlists for the genre, plus a card
 * that opens the YouTube Music page for it.
 */
@Composable
fun GenreMixScreen(
  navController: NavController,
  title: String,
  query: String,
  youtubeRoute: String,
  spotifyViewModel: SpotifyHomeViewModel = hiltViewModel(),
) {
  val playerConnection = LocalPlayerConnection.current ?: return
  var songs by remember { mutableStateOf<List<com.music.innertube.models.SongItem>>(emptyList()) }
  var playlists by remember { mutableStateOf<List<SpotifyPlaylist>>(emptyList()) }
  var loading by remember { mutableStateOf(true) }
  LaunchedEffect(query) {
    // Songs come from YouTube Music's own featured playlists for this genre, which are curated
    // by genre. Spotify has no genre tag on tracks here, so it can't be filtered reliably and
    // only the playlists are offered below. A random pick keeps it different on every visit.
    val words =
      title.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }
        .ifEmpty { listOf(title.lowercase()) }
    val pool = mutableListOf<com.music.innertube.models.SongItem>()
    val featured =
      com.music.innertube.YouTube.search(
          "$title music",
          com.music.innertube.YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST,
        )
        .getOrNull()
        ?.items
        .orEmpty()
        .filterIsInstance<com.music.innertube.models.PlaylistItem>()
    val onGenre = featured.filter { p -> words.any { p.title.lowercase().contains(it) } }
    for (p in onGenre.ifEmpty { featured }.shuffled().take(3)) {
      com.music.innertube.YouTube.playlist(p.id).getOrNull()?.songs?.let { pool.addAll(it) }
    }
    if (pool.size < 15) {
      val extra = listOf("best", "new", "top", "latest").random()
      com.music.innertube.YouTube.search(
          "$extra $title songs",
          com.music.innertube.YouTube.SearchFilter.FILTER_SONG,
        )
        .getOrNull()
        ?.items
        .orEmpty()
        .filterIsInstance<com.music.innertube.models.SongItem>()
        .let { pool.addAll(it) }
    }
    songs = pool.distinctBy { it.id }.shuffled().take(40)
    loading = false
    // Spotify playlists are shown only when their name actually mentions the genre.
    val r = Spotify.search(query, types = listOf("playlist"), limit = 20, offset = (0..20).random()).getOrNull()
    playlists =
      r?.playlists?.items.orEmpty()
        .filter { it.id.isNotBlank() && words.any { w -> it.name.lowercase().contains(w) } }
        .shuffled()
        .take(10)
  }
  val play: (Int, Boolean) -> Unit = { index, shuffle ->
    val list = if (shuffle) songs.shuffled() else songs
    if (list.isNotEmpty()) {
      playerConnection.playQueue(
        com.aria.music.playback.queues.ListQueue(
          title = title,
          items = list.map { it.toMediaItem() },
          startIndex = if (shuffle) 0 else index,
        ),
      )
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
  ) {
    item {
      Column(Modifier.padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(onClick = { play(0, false) }, enabled = songs.isNotEmpty()) { Text("Play") }
          OutlinedButton(onClick = { play(0, true) }, enabled = songs.isNotEmpty()) { Text("Shuffle") }
          OutlinedButton(onClick = { navController.navigate(youtubeRoute) }) {
            Text("On YouTube Music")
          }
        }
      }
    }
    if (loading) {
      item {
        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
    }
    if (playlists.isNotEmpty()) {
      item {
        Text(
          "Playlists on Spotify",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
      item {
        LazyRow(
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(playlists, key = { it.id }) { p ->
            Column(
              Modifier.width(140.dp).clickable {
                val cover = p.images.firstOrNull()?.url.orEmpty()
                navController.navigate(
                  "spotify_playlist/${p.id}?title=${URLEncoder.encode(p.name, "UTF-8")}&cover=${URLEncoder.encode(cover, "UTF-8")}",
                )
              },
            ) {
              AsyncImage(
                model = p.images.firstOrNull()?.url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.size(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
              )
              Text(
                p.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
              )
            }
          }
        }
      }
    }
    if (songs.isNotEmpty()) {
      item {
        Text(
          "Songs",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        )
      }
    }
    itemsIndexed(songs) { index, track ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.fillMaxWidth().clickable { play(index, false) }.padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        AsyncImage(
          model = track.thumbnail,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(52.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
          Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(
            track.artists.joinToString { it.name },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    if (!loading && songs.isEmpty() && playlists.isEmpty()) {
      item {
        Text(
          "Couldn't load songs for this genre. Check your connection and try again.",
          modifier = Modifier.padding(16.dp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    item { Spacer(Modifier.height(32.dp)) }
  }
}
