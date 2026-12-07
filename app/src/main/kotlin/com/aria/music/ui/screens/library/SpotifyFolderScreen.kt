package com.aria.music.ui.screens.library

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.R
import com.aria.music.spotify.Spotify
import com.aria.music.spotify.SpotifyMapper
import com.aria.music.spotify.models.SpotifyLibraryItem

/** The inside of a Spotify folder: its playlists and any folders nested in it. */
@Composable
fun SpotifyFolderScreen(navController: NavController, folderUri: String, title: String) {
  var items by remember { mutableStateOf<List<SpotifyLibraryItem>?>(null) }
  LaunchedEffect(folderUri) {
    val out = ArrayList<SpotifyLibraryItem>()
    var offset = 0
    var guard = 0
    while (guard++ < 40) {
      val page = Spotify.myLibraryNode(folderUri = folderUri, limit = 50, offset = offset).getOrNull() ?: break
      out += page.items
      offset += 50
      if (page.items.isEmpty() || offset >= page.total) break
    }
    items = out
  }
  val list = items
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
  ) {
    item {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(16.dp),
      )
    }
    if (list == null) {
      item {
        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
          com.aria.music.ui.component.AriaSpinner()
        }
      }
    } else if (list.isEmpty()) {
      item {
        Text(
          "This folder is empty.",
          modifier = Modifier.padding(16.dp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    items(list.orEmpty(), key = { it.uri }) { item ->
      when (item) {
        is SpotifyLibraryItem.Folder ->
          FolderRow(
            name = item.folder.name,
            subtitle = "${item.folder.totalChildren} items",
            cover = null,
            onClick = {
              navController.navigate(
                "spotify_folder/${Uri.encode(item.folder.uri)}?title=${Uri.encode(item.folder.name)}",
              )
            },
          )
        is SpotifyLibraryItem.Playlist -> {
          val cover = SpotifyMapper.getPlaylistThumbnail(item.playlist)
          FolderRow(
            name = item.playlist.name,
            subtitle = "Playlist",
            cover = cover,
            onClick = {
              navController.navigate(
                "spotify_playlist/${item.playlist.id}?title=${Uri.encode(item.playlist.name)}&cover=${Uri.encode(cover.orEmpty())}",
              )
            },
          )
        }
      }
    }
  }
}

@Composable
private fun FolderRow(name: String, subtitle: String, cover: String?, onClick: () -> Unit) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(56.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
      if (cover != null) {
        AsyncImage(model = cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
      } else {
        Icon(painter = painterResource(R.drawable.folder), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      }
    }
    Spacer(Modifier.width(14.dp))
    Column(Modifier.weight(1f)) {
      Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
