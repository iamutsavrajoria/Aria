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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.blur
import com.aria.music.constants.HomeLayoutKey
import com.aria.music.utils.rememberPreference
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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

/** The page behind a Home row's arrow: banner, title, Play and Shuffle for songs, then every item. */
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
  val entries = row?.entries.orEmpty()
  val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

  // The 3-dot menu: the same On/Off switch as Customise Home.
  val (layoutRaw, setLayoutRaw) = rememberPreference(HomeLayoutKey, "")
  val layout = remember(layoutRaw) { HomeLayout.parse(layoutRaw) }
  val onHome = layout.firstOrNull { it.id == rowId }?.enabled ?: true
  var menuOpen by remember { mutableStateOf(false) }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {},
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = { menuOpen = true }) {
            Icon(painterResource(R.drawable.more_vert), contentDescription = "More")
          }
          DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
              text = { Text("Show on Home") },
              trailingIcon = { Text(if (onHome) "On" else "Off", fontWeight = FontWeight.Bold) },
              onClick = {
                menuOpen = false
                setLayoutRaw(
                  HomeLayout.encode(
                    layout.map { if (it.id == rowId) it.copy(enabled = !onHome) else it },
                  ),
                )
              },
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
    containerColor = MaterialTheme.colorScheme.background,
  ) { inner ->
    if (row == null) return@Scaffold
    val trailingPlay = row.style == HomeRowStyle.Circle || row.style == HomeRowStyle.Artist
    val asList =
      row.isSongList || trailingPlay || row.style == HomeRowStyle.Compact2 ||
        row.style == HomeRowStyle.Compact3
    val sections: List<Pair<String?, List<HomeEntry>>> =
      if (row.groupOrder.isEmpty()) listOf(null to entries)
      else row.groupOrder.mapNotNull { g -> entries.filter { it.group == g }.takeIf { it.isNotEmpty() }?.let { g to it } }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = bottom + 16.dp),
    ) {
      item(key = "banner") {
        PageBanner(imageUrl = entries.firstOrNull()?.imageUrl, topPadding = inner.calculateTopPadding())
      }
      item(key = "title") {
        Text(
          row.title,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
      if (row.isSongList && row.playAll != null) {
        item(key = "actions") {
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          ) {
            GlassAction("Play", R.drawable.play) { row.playAll?.invoke() }
            GlassAction("Shuffle", R.drawable.shuffle) {
              row.playAll?.invoke()
              playerConnection?.player?.shuffleModeEnabled = true
            }
          }
        }
      }
      sections.forEach { (group, list) ->
        if (group != null) {
          item(key = "h_$group") {
            Text(
              group,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            )
          }
        }
        when {
          row.style == HomeRowStyle.Video ->
            items(list.size) { HomeVideoTile(list[it], Modifier.fillMaxWidth()) }
          asList || group == "Albums" ->
            items(list.size) { i ->
              ListRow(
                number = i + 1,
                e = list[i],
                circle = trailingPlay,
                showNumber = row.isSongList && group != "Albums",
                trailingPlay = trailingPlay || (row.isSongList && list[i].onPlay != null),
              )
            }
          else ->
            // Playlists and covers: a grid, built from rows of tiles.
            items((list.size + 2) / 3) { r ->
              Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 3) {
                  val e = list.getOrNull(r * 3 + c)
                  if (e != null) HomeTile(e, size = 100.dp) else Spacer(Modifier.width(116.dp))
                }
              }
            }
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
        .clip(RoundedCornerShape(percent = 50))
        .clickable(onClick = onClick)
        .padding(horizontal = 26.dp, vertical = 12.dp),
  ) {
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
    Text(label, fontWeight = FontWeight.SemiBold)
  }
}

/** The first item's cover, blurred and faded into the page, with the theme colour over it. */
@Composable
private fun PageBanner(imageUrl: String?, topPadding: androidx.compose.ui.unit.Dp) {
  Box(modifier = Modifier.fillMaxWidth().height(180.dp + topPadding)) {
    AsyncImage(
      model = imageUrl,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.surfaceContainerHighest)
          .blur(28.dp),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                MaterialTheme.colorScheme.background,
              ),
            ),
          ),
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListRow(number: Int, e: HomeEntry, circle: Boolean, showNumber: Boolean, trailingPlay: Boolean) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .combinedClickable(onClick = e.onClick, onLongClick = e.onLongClick)
        .padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    if (showNumber) {
      Text(
        "$number",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(32.dp),
      )
    }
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
    if (trailingPlay && e.onPlay != null) {
      IconButton(
        onClick = e.onPlay,
        modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
      ) {
        Icon(painterResource(R.drawable.play), contentDescription = "Play", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
      }
    }
  }
}
