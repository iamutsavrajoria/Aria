package com.aria.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aria.music.R
import com.aria.music.constants.GridThumbnailHeight
import com.aria.music.constants.ThumbnailCornerRadius
import com.aria.music.viewmodels.SpotifyHomeRow
import com.aria.music.viewmodels.SpotifyHomeTile

/**
 * Body of one Spotify Home row (the title is drawn by the caller with NavigationTitle).
 * Track rows are a 4-row list grid like Quick picks; everything else is a row of covers.
 */
@Composable
fun SpotifyHomeRowContent(
  row: SpotifyHomeRow,
  resolvingId: String?,
  contentPadding: PaddingValues,
  onTrackClick: (index: Int) -> Unit,
  onTileClick: (SpotifyHomeTile) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (row.tiles.all { it is SpotifyHomeTile.Track }) {
    val rows = minOf(4, row.tiles.size)
    SnapLazyHorizontalGrid(
      rows = GridCells.Fixed(rows),
      contentPadding = contentPadding,
      modifier = modifier.fillMaxWidth().height((64 * rows).dp),
    ) {
      itemsIndexed(row.tiles, key = { _, tile -> tile.key }) { index, tile ->
        SpotifyTrackRowItem(
          tile = tile as SpotifyHomeTile.Track,
          isResolving = resolvingId == tile.track.id,
          onClick = { onTrackClick(index) },
        )
      }
    }
  } else {
    SnapLazyRow(contentPadding = contentPadding, modifier = modifier) {
      itemsIndexed(row.tiles, key = { _, tile -> tile.key }) { _, tile ->
        SpotifyCoverTile(tile = tile, onClick = { onTileClick(tile) })
      }
    }
  }
}

@Composable
private fun SpotifyTrackRowItem(
  tile: SpotifyHomeTile.Track,
  isResolving: Boolean,
  onClick: () -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.width(300.dp)
        .height(64.dp)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
      AsyncImage(
        model = tile.imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxSize()
            .clip(RoundedCornerShape(ThumbnailCornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
      )
      if (isResolving) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.fillMaxSize()
              .clip(RoundedCornerShape(ThumbnailCornerRadius))
              .background(Color.Black.copy(alpha = 0.5f)),
        ) {
          com.aria.music.ui.component.AriaSpinner(
            strokeWidth = 2.dp,
            color = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = tile.title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      tile.subtitle?.let {
        Text(
          text = it,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.secondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun SpotifyCoverTile(tile: SpotifyHomeTile, onClick: () -> Unit) {
  val isArtist = tile is SpotifyHomeTile.Artist
  val shape = if (isArtist) CircleShape else RoundedCornerShape(ThumbnailCornerRadius)
  Column(
    horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
    modifier =
      Modifier.width(GridThumbnailHeight + 16.dp)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .padding(8.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(GridThumbnailHeight)
          .clip(shape)
          .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
      if (tile.imageUrl != null) {
        AsyncImage(
          model = tile.imageUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Icon(
          painter =
            painterResource(
              when (tile) {
                is SpotifyHomeTile.Artist -> R.drawable.artist
                is SpotifyHomeTile.Album -> R.drawable.album
                else -> R.drawable.queue_music
              },
            ),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(GridThumbnailHeight / 3),
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = tile.title,
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = FontWeight.Bold,
      maxLines = if (isArtist) 1 else 2,
      overflow = TextOverflow.Ellipsis,
      textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
      modifier = Modifier.fillMaxWidth(),
    )
    tile.subtitle?.let {
      Text(
        text = it,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.secondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/** Shown on Home when Spotify isn't connected, so the Spotify rows can be turned on. */
@Composable
fun SpotifyConnectCard(onConnect: () -> Unit, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.secondaryContainer,
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.clickable(onClick = onConnect).padding(16.dp),
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_spotify),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(32.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Connect Spotify",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
          text = "Get Spotify's recommendations on your Home. No Premium needed.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
    }
  }
}
