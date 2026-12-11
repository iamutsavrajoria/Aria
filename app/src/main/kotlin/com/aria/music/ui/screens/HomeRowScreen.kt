package com.aria.music.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.ui.component.glassCard
import com.aria.music.viewmodels.HomeViewModel
import com.aria.music.viewmodels.SpotifyHomeViewModel

private val songListRows = setOf("top_tracks", "rec_songs")

/** The page behind a Home row's arrow: every item of that row (50 top tracks, 30 top artists...). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeRowScreen(navController: NavController, rowId: String) {
  // Share the Home screen's own view models, so this page shows exactly what the row showed.
  val homeEntry = remember(navController.currentBackStackEntry) {
    runCatching { navController.getBackStackEntry("home") }.getOrNull()
  }
  val viewModel: HomeViewModel =
    if (homeEntry != null) hiltViewModel(homeEntry) else hiltViewModel()
  val spotifyViewModel: SpotifyHomeViewModel =
    if (homeEntry != null) hiltViewModel(homeEntry) else hiltViewModel()
  val snackbarHostState = remember { SnackbarHostState() }
  val playerConnection = LocalPlayerConnection.current
  val rows = rememberHomeRows(navController, snackbarHostState, viewModel, spotifyViewModel)
  val row = rows.firstOrNull { it.id == rowId }
  val entries = row?.entries.orEmpty().take(row?.pageLimit ?: 0)
  val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = { Text(row?.title ?: "", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
  ) { inner ->
    if (row == null) return@Scaffold
    val top = inner.calculateTopPadding()
    when {
      rowId in songListRows || row.style == HomeRowStyle.Circle ||
        row.style == HomeRowStyle.Compact2 || row.style == HomeRowStyle.Compact3 ->
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(top = top, bottom = bottom + 16.dp),
        ) {
          if (rowId == "top_tracks") {
            item(key = "banner") {
              TopBanner(
                title = row.title,
                imageUrl = entries.firstOrNull()?.imageUrl,
                onPlay = { row.playAll?.invoke() },
                onShuffle = {
                  row.playAll?.invoke()
                  playerConnection?.player?.shuffleModeEnabled = true
                },
              )
            }
          } else if (row.playAll != null) {
            item(key = "actions") {
              Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              ) {
                GlassAction("Play", R.drawable.play) { row.playAll?.invoke() }
                GlassAction("Shuffle", R.drawable.shuffle) {
                  row.playAll?.invoke()
                  playerConnection?.player?.shuffleModeEnabled = true
                }
              }
            }
          }
          itemsIndexed(entries, key = { _, e -> e.key }) { index, e ->
            ListRow(index + 1, e, circle = row.style == HomeRowStyle.Circle)
          }
        }
      row.style == HomeRowStyle.Video ->
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(top = top, bottom = bottom + 16.dp, start = 8.dp, end = 8.dp),
        ) {
          items(entries, key = { it.key }) { HomeVideoTile(it, Modifier.fillMaxWidth()) }
        }
      else ->
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = if (row.style == HomeRowStyle.Cover) 164.dp else 132.dp),
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(top = top, bottom = bottom + 16.dp, start = 4.dp, end = 4.dp),
        ) {
          items(entries, key = { it.key }) {
            HomeTile(
              it,
              size = if (row.style == HomeRowStyle.Cover) 148.dp else 112.dp,
              rounded = if (row.style == HomeRowStyle.Artist) 20.dp else 12.dp,
            )
          }
        }
    }
  }
}

@Composable
private fun GlassAction(label: String, icon: Int, onClick: () -> Unit) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier =
      Modifier.glassCard(RoundedCornerShape(percent = 50))
        .clickable(onClick = onClick)
        .padding(horizontal = 22.dp, vertical = 12.dp),
  ) {
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
    Text(label, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun TopBanner(title: String, imageUrl: String?, onPlay: () -> Unit, onShuffle: () -> Unit) {
  Column {
    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
      AsyncImage(
        model = imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Transparent, MaterialTheme.colorScheme.background),
              ),
            ),
      )
      Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
      )
    }
    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
      GlassAction("Play", R.drawable.play, onPlay)
      GlassAction("Shuffle", R.drawable.shuffle, onShuffle)
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListRow(number: Int, e: HomeEntry, circle: Boolean) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .combinedClickable(onClick = e.onClick, onLongClick = e.onLongClick)
        .padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    Text(
      "$number",
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(32.dp),
    )
    AsyncImage(
      model = e.imageUrl,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.size(52.dp)
          .clip(if (circle) CircleShape else RoundedCornerShape(8.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
      Text(e.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      e.subtitle?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
    if (circle && e.onPlay != null) {
      IconButton(
        onClick = e.onPlay,
        modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
      ) {
        Icon(painterResource(R.drawable.play), contentDescription = "Play", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
      }
    }
  }
}
