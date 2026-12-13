package com.aria.music.ui.screens.playlist

import com.aria.music.ui.component.glassIfOn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import com.aria.music.spotify.models.SpotifyAlbum
import com.aria.music.viewmodels.SpotifyHomeViewModel
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBarsPadding

/** A saved Spotify album: cover, play and shuffle, and the track list. Songs play via YouTube. */
@Composable
fun SpotifyAlbumScreen(
  navController: NavController,
  albumId: String,
  title: String,
  cover: String,
  spotifyViewModel: SpotifyHomeViewModel = hiltViewModel(),
) {
  val playerConnection = LocalPlayerConnection.current ?: return
  var album by remember { mutableStateOf<SpotifyAlbum?>(null) }
  var failed by remember { mutableStateOf(false) }
  LaunchedEffect(albumId) {
    val result = Spotify.album(albumId)
    album = result.getOrNull()
    failed = result.isFailure
  }
  val tracks = album?.tracks?.items.orEmpty()
  val context = androidx.compose.ui.platform.LocalContext.current
  val play: (Int, Boolean) -> Unit = { index, shuffle ->
    val list = if (shuffle) tracks.shuffled() else tracks
    spotifyViewModel.playTracks(
      title = title,
      tracks = list,
      startIndex = if (shuffle) 0 else index,
      onQueueReady = { playerConnection.playQueue(it) },
      onError = {
        android.widget.Toast.makeText(
            context,
            "Couldn't find a playable version of this song",
            android.widget.Toast.LENGTH_SHORT,
          )
          .show()
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
  ) {
    item {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
      ) {
        AsyncImage(
          model = cover.ifBlank { album?.images?.firstOrNull()?.url },
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(220.dp)
              .clip(RoundedCornerShape(20.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Spacer(Modifier.height(14.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = album?.artists?.joinToString { it.name }.orEmpty(),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(onClick = { play(0, false) }, enabled = tracks.isNotEmpty(), colors = com.aria.music.ui.component.glassPrimaryButtonColors(), modifier = Modifier.glassIfOn(androidx.compose.foundation.shape.RoundedCornerShape(50))) { Text("Play") }
          Button(onClick = { play(0, true) }, enabled = tracks.isNotEmpty(), colors = com.aria.music.ui.component.glassSecondaryButtonColors(), modifier = Modifier.glassIfOn(androidx.compose.foundation.shape.RoundedCornerShape(50))) {
            Text("Shuffle")
          }
        }
      }
    }
    if (album == null && !failed) {
      item {
        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
          com.aria.music.ui.component.AriaSpinner()
        }
      }
    }
    if (failed) {
      item {
        Text(
          "Couldn't load this album.",
          modifier = Modifier.padding(16.dp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    itemsIndexed(tracks) { index, track ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.fillMaxWidth().clickable { play(index, false) }.padding(horizontal = 20.dp, vertical = 10.dp),
      ) {
        Text(
          text = "${index + 1}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.width(32.dp),
        )
        Column(Modifier.weight(1f)) {
          Text(
            track.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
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
    item { Spacer(Modifier.height(32.dp)) }
  }
}
