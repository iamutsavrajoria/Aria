package com.aria.music.ui.screens

import com.aria.music.ui.component.AriaSwitch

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
import androidx.compose.material3.Switch
import androidx.compose.ui.window.Popup
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.LaunchedEffect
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
import com.aria.music.ui.component.glassCardContentColor
import com.aria.music.viewmodels.HomeViewModel
import com.aria.music.viewmodels.SpotifyHomeViewModel

private val pageSubtitles =
  mapOf(
    "keep_listening" to "20 songs: 10 last played, 10 from your liked songs",
    "top_tracks" to "50 songs from the last 30 days",
    "top_artists" to "Last 30 days",
    "your_playlists" to "Playlists you made",
    "mfy_spotify" to "Mixes made by Spotify",
    "mfy_youtube" to "Mixes made by YouTube Music",
    "rec_songs" to "Songs picked for your taste",
    "rec_playlists" to "Made by Spotify and YouTube Music",
    "discover_songs" to "Songs you have never played",
    "discover_artists" to "Artists you have never played",
    "new_releases" to "New songs and albums",
    "community" to "Public playlists from YouTube and Spotify",
    "music_videos" to "Related to what you play",
    "pod_keep" to "Episodes you started",
    "pod_shows" to "Shows you follow",
    "pod_latest" to "From shows you follow",
    "pod_top_eps" to "Popular on YouTube Music",
    "pod_rec_eps" to "From shows you don't follow yet",
    "pod_rec_shows" to "Picked from what you follow and play",
    "pod_top_shows" to "Popular right now",
  )

/** The page behind a Home row's arrow, in the look of the Home details mockups. */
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
  val isPod = rowId.startsWith("pod_")
  val podEntry = remember(navController.currentBackStackEntry) {
    runCatching { navController.getBackStackEntry(Screens.Podcast.route) }.getOrNull()
  }
  val podViewModel: com.aria.music.viewmodels.PodcastsViewModel =
    if (podEntry != null) hiltViewModel(podEntry) else hiltViewModel()
  val rows =
    if (isPod) rememberPodcastRows(navController, snackbarHostState, podViewModel, false, rowId)
    else rememberHomeRows(navController, snackbarHostState, viewModel, spotifyViewModel)
  val row = rows.firstOrNull { it.id == rowId }
  LaunchedEffect(rowId) {
    PodcastGenres.firstOrNull { "pod_genre_${it.first}" == rowId }?.let { podViewModel.loadGenre(it.second) }
  }
  val entries = row?.entries.orEmpty()
  val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

  // The 3-dot menu: the same On/Off switch as Customise Home.
  val (layoutRaw, setLayoutRaw) = rememberPreference(HomeLayoutKey, "")
  val layout = remember(layoutRaw) { HomeLayout.parse(layoutRaw) }
  val (podOffRaw, setPodOffRaw) = rememberPreference(com.aria.music.constants.PodcastRowsOffKey, "")
  val podOff = remember(podOffRaw) { podOffRaw.split(',').filter { it.isNotBlank() }.toSet() }
  val onHome = if (isPod) rowId !in podOff else layout.firstOrNull { it.id == rowId }?.enabled ?: true
  var menuOpen by remember { mutableStateOf(false) }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    containerColor = MaterialTheme.colorScheme.background,
  ) { _ ->
    if (row == null) return@Scaffold
    val trailingPlay = row.style == HomeRowStyle.Circle || row.style == HomeRowStyle.Artist
    val songRows = row.isSongList || row.style == HomeRowStyle.Compact2
    val sections: List<Pair<String?, List<HomeEntry>>> =
      if (row.groupOrder.isEmpty()) listOf(null to entries)
      else row.groupOrder.mapNotNull { g -> entries.filter { it.group == g }.takeIf { it.isNotEmpty() }?.let { g to it } }

    Box(Modifier.fillMaxSize()) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottom + 16.dp),
      ) {
        item(key = "banner") { PageBanner(entries.mapNotNull { it.imageUrl }.distinct().take(4)) }
        item(key = "title") {
          Column(Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 8.dp)) {
            Text(row.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            (pageSubtitles[rowId] ?: row.subtitle)?.let {
              Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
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
        if (entries.isEmpty()) {
          item(key = "empty") {
            Text(
              "Loading…",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(32.dp),
            )
          }
        }
        sections.forEach { (group, list) ->
          if (group != null) {
            item(key = "h_$group") {
              Text(
                group,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
              )
            }
          }
          when {
            row.style == HomeRowStyle.Video ->
              items(list.size) { HomeVideoTile(list[it], Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) }
            trailingPlay ->
              items(list.size) { i -> PageListRow(list[i], circle = true, play = true, dots = false) }
            songRows || group == "Songs" ->
              items(list.size) { i ->
                // New Releases songs get a play button; the other song pages get the 3-dot menu.
                val playBtn = row.id == "new_releases"
                PageListRow(list[i], circle = false, play = playBtn, dots = !playBtn && list[i].onLongClick != null)
              }
            row.id == "mfy_spotify" -> {
              // Spotify's Made for You page: one strip per shelf.
              item(key = "strip_$group") {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 12.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) { items(list.size) { HomeTile(list[it], size = 140.dp) } }
              }
            }
            else ->
              // Playlists, mixes, albums: two big covers per row.
              items((list.size + 1) / 2) { r ->
                Row(
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
                ) {
                  for (c in 0 until 2) {
                    val e = list.getOrNull(r * 2 + c)
                    if (e != null) PageGridTile(e, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                  }
                }
              }
          }
        }
      }

      // Floating back and 3-dot buttons over the banner.
      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
      ) {
        CircleButton(R.drawable.arrow_back, "Back") { navController.navigateUp() }
        CircleButton(R.drawable.more_vert, "More") { menuOpen = !menuOpen }
      }
      if (menuOpen) {
        Popup(
          alignment = Alignment.TopEnd,
          offset = IntOffset(-36, 170),
          onDismissRequest = { menuOpen = false },
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier =
              Modifier.clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
          ) {
            Text(if (isPod) "Show on Podcasts" else "Show on Home", fontWeight = FontWeight.Medium)
            AriaSwitch(
              checked = onHome,
              onCheckedChange = {
                if (isPod) setPodOffRaw((if (it) podOff - rowId else podOff + rowId).joinToString(","))
                else setLayoutRaw(HomeLayout.encode(layout.map { l -> if (l.id == rowId) l.copy(enabled = it) else l }))
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CircleButton(icon: Int, description: String, onClick: () -> Unit) {
  IconButton(
    onClick = onClick,
    // A frosted look, not the live backdrop glass: this page is its own backdrop.
    modifier = Modifier.size(40.dp).glassCard(CircleShape),
  ) {
    Icon(painterResource(icon), contentDescription = description, tint = glassCardContentColor())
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

/** A 2x2 collage of the first covers, blurred and faded into the page. */
@Composable
private fun PageBanner(covers: List<String>) {
  val bg = MaterialTheme.colorScheme.background
  Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
    Column(Modifier.fillMaxSize().blur(18.dp)) {
      for (r in 0 until 2) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
          for (c in 0 until 2) {
            AsyncImage(
              model = covers.getOrNull((r * 2 + c) % maxOf(covers.size, 1)),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
          }
        }
      }
    }
    Box(
      Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), bg))),
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageListRow(e: HomeEntry, circle: Boolean, play: Boolean, dots: Boolean) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .combinedClickable(onClick = e.onClick, onLongClick = e.onLongClick)
        .padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    AsyncImage(
      model = e.imageUrl,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.size(if (circle) 56.dp else 52.dp)
          .clip(if (circle) CircleShape else RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
    Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
      Text(e.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      e.subtitle?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
    if (play && e.onPlay != null) {
      IconButton(
        onClick = e.onPlay,
        modifier =
          Modifier.size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
      ) {
        Icon(painterResource(R.drawable.play), contentDescription = "Play", modifier = Modifier.size(20.dp))
      }
    } else if (dots) {
      IconButton(onClick = { e.onLongClick?.invoke() }) {
        Icon(painterResource(R.drawable.more_vert), contentDescription = "More")
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageGridTile(e: HomeEntry, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = e.onClick, onLongClick = e.onLongClick),
  ) {
    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
      AsyncImage(model = e.imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(10.dp)
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = e.onPlay ?: e.onClick),
      ) {
        Icon(painterResource(R.drawable.play), contentDescription = "Open", tint = Color.White, modifier = Modifier.size(18.dp))
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(e.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    e.subtitle?.let {
      Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}
