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
  var tracks by remember { mutableStateOf<List<SpotifyTrack>>(emptyList()) }
  var playlists by remember { mutableStateOf<List<SpotifyPlaylist>>(emptyList()) }
  var loading by remember { mutableStateOf(true) }
  LaunchedEffect(query) {
    // Different songs every visit: random page of Spotify's genre playlists, then a random
    // sample of their tracks. Playlists whose name doesn't mention the genre are skipped.
    val words =
      title.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.ifEmpty { listOf(title.lowercase()) }
    val offset = (0..30).random()
    val r =
      Spotify.search(query, types = listOf("playlist"), limit = 20, offset = offset).getOrNull()
        ?: Spotify.search(query, types = listOf("playlist"), limit = 20).getOrNull()
    val found = r?.playlists?.items.orEmpty().filter { it.id.isNotBlank() }
    playlists = found.shuffled().take(12)
    val onGenre =
      found.filter { p -> words.any { p.name.lowercase().contains(it) } }.ifEmpty { found }
    val picked = onGenre.shuffled().take(3)
    val pool = mutableListOf<SpotifyTrack>()
    for (p in picked) {
      val total = p.tracks?.total ?: 0
      val off = if (total > 60) (0..(total - 50)).random() else 0
      Spotify.playlistTracks(p.id, limit = 50, offset = off).getOrNull()?.items.orEmpty()
        .mapNotNullTo(pool) { it.track?.takeIf { t -> t.id.isNotBlank() && !t.isLocal } }
    }
    tracks =
      if (pool.isNotEmpty()) pool.distinctBy { it.id }.shuffled().take(40)
      else
        Spotify.search(query, types = listOf("track"), limit = 20, offset = (0..40).random())
          .getOrNull()?.tracks?.items.orEmpty().shuffled()
    loading = false
  }
  val play: (Int, Boolean) -> Unit = { index, shuffle ->
    spotifyViewModel.playTracks(
      title = title,
      tracks = if (shuffle) tracks.shuffled() else tracks,
      startIndex = if (shuffle) 0 else index,
      onQueueReady = { playerConnection.playQueue(it) },
      onError = {},
    )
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
          Button(onClick = { play(0, false) }, enabled = tracks.isNotEmpty()) { Text("Play") }
          OutlinedButton(onClick = { play(0, true) }, enabled = tracks.isNotEmpty()) { Text("Shuffle") }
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
          "Spotify playlists",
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
    if (tracks.isNotEmpty()) {
      item {
        Text(
          "Songs from Spotify",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        )
      }
    }
    itemsIndexed(tracks) { index, track ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.fillMaxWidth().clickable { play(index, false) }.padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        AsyncImage(
          model = track.album?.images?.firstOrNull()?.url,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(52.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
          Text(track.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    if (!loading && tracks.isEmpty() && playlists.isEmpty()) {
      item {
        Text(
          "Connect Spotify in Settings to see Spotify songs here, or open this genre on YouTube Music.",
          modifier = Modifier.padding(16.dp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    item { Spacer(Modifier.height(32.dp)) }
  }
}
