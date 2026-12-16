@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.aria.music.ui.screens.podcast

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.music.innertube.models.SongItem
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.constants.PodcastRowsOffKey
import com.aria.music.extensions.toMediaItem
import com.aria.music.models.toMediaMetadata
import com.aria.music.playback.queues.ListQueue
import com.aria.music.ui.component.glassCard
import com.aria.music.ui.screens.HomeRowBody
import com.aria.music.ui.screens.HomeRowTitle
import com.aria.music.ui.screens.rememberPodcastRows
import com.aria.music.utils.rememberPreference
import com.aria.music.viewmodels.PodcastsViewModel


@Composable
fun PodcastsScreen(
  navController: NavController,
  viewModel: PodcastsViewModel = hiltViewModel(),
) {
  val playerConnection = LocalPlayerConnection.current
  val podcasts by viewModel.podcasts.collectAsState()
  val newEpisodes by viewModel.newEpisodes.collectAsState()
  val topEpisodes by viewModel.topEpisodes.collectAsState()
  val exploreSections by viewModel.exploreSections.collectAsState()
  val isLoading by viewModel.isLoading.collectAsState()
  val isRefreshing by viewModel.isRefreshing.collectAsState()
  val loadFailed by viewModel.loadFailed.collectAsState()
  val (rowsOffRaw, _) = rememberPreference(PodcastRowsOffKey, "")
  val rowsOff = remember(rowsOffRaw) { rowsOffRaw.split(',').filter { it.isNotBlank() }.toSet() }
  var unplayedOnly by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  val rows = com.aria.music.ui.screens.rememberPodcastRows(navController, snackbarHostState, viewModel, unplayedOnly)
  val lazyListState = rememberLazyListState()
  val pullRefreshState = rememberPullToRefreshState()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      lazyListState.animateScrollToItem(0)
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }
  LaunchedEffect(Unit) {
    viewModel.loadNewEpisodes()
    viewModel.loadPodcastSections()
  }
  // The suggestions need more of YouTube's podcast shelves than the first page.
  LaunchedEffect(exploreSections.isNotEmpty()) {
    if (exploreSections.isNotEmpty()) viewModel.loadMorePodcastSections()
  }

  val hero = remember(newEpisodes, topEpisodes) { (newEpisodes.ifEmpty { topEpisodes }).take(5) }
  val shown = rows.filter { it.id !in rowsOff && it.entries.isNotEmpty() }
  val nothing = !isLoading && podcasts.isEmpty() && shown.isEmpty()

  PullToRefreshBox(
    state = pullRefreshState,
    isRefreshing = isRefreshing,
    onRefresh = viewModel::refresh,
    indicator = {
      com.aria.music.ui.component.AriaLoadingIndicator(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
      )
    },
    modifier = Modifier.fillMaxSize(),
  ) {
    LazyColumn(
      state = lazyListState,
      contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
      modifier = Modifier.fillMaxSize(),
    ) {
      // Queue, Downloads and Unplayed.
      item(key = "chips") {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          PodChip("Queue", R.drawable.queue_music, false) {
            val list = newEpisodes.filter { PodcastProgressPlayed(it).not() }
            if (list.isEmpty()) return@PodChip
            playerConnection?.playQueue(
              ListQueue(title = "Podcast queue", items = list.map { it.toMediaMetadata().toMediaItem() }),
            )
          }
          PodChip("Downloads", R.drawable.download, false) { navController.navigate("auto_playlist/downloaded") }
          PodChip("Unplayed", R.drawable.done, unplayedOnly) { unplayedOnly = !unplayedOnly }
        }
      }

      if (hero.isNotEmpty()) {
        item(key = "hero") { EpisodeHero(hero) }
      }

      if (isLoading && shown.isEmpty()) {
        item(key = "loading") { PodSkeleton() }
      }

      if (nothing) {
        item(key = "empty") {
          PodEmpty(
            failed = loadFailed,
            onBrowse = { navController.navigate("home_row/pod_top_shows") },
            onRetry = viewModel::refresh,
          )
        }
      }

      shown.forEach { row ->
        item(key = "${row.id}_title") {
          HomeRowTitle(
            title = row.title,
            subtitle = row.subtitle,
            onPlayAll = null,
            onSeeMore = { navController.navigate("home_row/${row.id}") },
          )
        }
        item(key = "${row.id}_body") {
          HomeRowBody(row, row.homeEntries ?: row.entries.take(row.homeLimit))
        }
      }

      item(key = "genres_title") {
        HomeRowTitle("Podcast Genres", "Browse by what you feel like hearing", null, null)
      }
      item(key = "genres") {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(com.aria.music.ui.screens.PodcastGenres.size) { i ->
            val (gid, name, argb) = com.aria.music.ui.screens.PodcastGenres[i]
            val color = Color(argb)
            Box(
              contentAlignment = Alignment.BottomStart,
              modifier =
                Modifier.width(150.dp)
                  .height(76.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f))))
                  .clickable { navController.navigate("home_row/pod_genre_$gid") }
                  .padding(12.dp),
            ) {
              Text(name, color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
      item(key = "bottom_space") { Spacer(Modifier.height(24.dp)) }
    }
    SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
  }
}

private fun PodcastProgressPlayed(e: SongItem): Boolean =
  (com.aria.music.utils.PodcastProgress.get(e.id)?.finished == true) ||
    (e.playedPercent ?: 0) >= com.aria.music.utils.PodcastProgress.REMOTE_PLAYED_PERCENT

@Composable
private fun PodChip(label: String, icon: Int, selected: Boolean, onClick: () -> Unit) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier =
      Modifier.glassCard(RoundedCornerShape(percent = 50))
        .clip(RoundedCornerShape(percent = 50))
        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 8.dp),
  ) {
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
    Text(label, style = MaterialTheme.typography.labelLarge)
  }
}

private val TapeLabelColors =
  listOf(
    Color(0xFFCDBBEB),
    Color(0xFFB9E3D8),
    Color(0xFFF0C4CC),
    Color(0xFFF3DDB0),
    Color(0xFFBFD7F0),
  )

/**
 * The featured episodes as cassette tapes you swipe through. The panel behind takes on the
 * current cover, blurred, like the disc carousel on the music tab. Tapping a tape plays it.
 */
@Composable
private fun EpisodeHero(episodes: List<SongItem>) {
  val playerConnection = LocalPlayerConnection.current
  val pager = rememberPagerState { episodes.size }
  val progress by com.aria.music.utils.PodcastProgress.entries.collectAsState()
  val playing by
    (playerConnection?.isPlaying ?: remember { kotlinx.coroutines.flow.MutableStateFlow(false) })
      .collectAsState()
  val nowId by
    (playerConnection?.mediaMetadata
        ?: remember {
          kotlinx.coroutines.flow.MutableStateFlow<com.aria.music.models.MediaMetadata?>(null)
        })
      .collectAsState()
  val spin = androidx.compose.animation.core.rememberInfiniteTransition(label = "reels")
  val reelAngle by
    spin.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        androidx.compose.animation.core.infiniteRepeatable(
          androidx.compose.animation.core.tween(
            5000,
            easing = androidx.compose.animation.core.LinearEasing,
          ),
        ),
      label = "angle",
    )
  val current = episodes[pager.currentPage.coerceIn(0, episodes.lastIndex)]

  Column(modifier = Modifier.padding(vertical = 8.dp)) {
    Box(
      modifier =
        Modifier.padding(horizontal = 16.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(28.dp))
          .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
      // The current cover, blurred, behind the tapes.
      androidx.compose.animation.Crossfade(
        targetState = current.thumbnail,
        animationSpec = androidx.compose.animation.core.tween(600),
        modifier = Modifier.matchParentSize(),
        label = "tapePanel",
      ) { url ->
        AsyncImage(
          model = url,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxSize()
              .blur(14.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
              .graphicsLayer { alpha = 0.3f },
        )
      }
      Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)))

      Column {
        HorizontalPager(
          state = pager,
          contentPadding = PaddingValues(horizontal = 28.dp),
          pageSpacing = 14.dp,
          modifier = Modifier.padding(top = 20.dp),
        ) { page ->
          val e = episodes[page]
          val label = TapeLabelColors[(e.artists.firstOrNull()?.name ?: e.title).hashCode().let { kotlin.math.abs(it) } % TapeLabelColors.size]
          val spinning = playing && nowId?.id == e.id
          Tape(
            show = e.artists.firstOrNull()?.name.orEmpty(),
            title = e.title,
            label = label,
            angle = if (spinning) reelAngle else 0f,
            onClick = {
              playerConnection?.playQueue(
                ListQueue(
                  title = "New episodes",
                  items = episodes.map { it.toMediaMetadata().toMediaItem() },
                  startIndex = page,
                ),
              )
            },
          )
        }
        Spacer(Modifier.height(12.dp))
        Text(
          text = current.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 28.dp),
        )
        val entry = progress[current.id]
        val subtitle =
          when {
            entry?.remainingMs != null && entry.isInProgress ->
              "${(entry.remainingMs!! / 60000).coerceAtLeast(1)} min left of ${entry.durationMs / 60000} min"
            current.duration != null -> "${(current.duration!! / 60).coerceAtLeast(1)} min"
            else -> ""
          }
        if (subtitle.isNotEmpty()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 28.dp),
          )
        }
        Row(
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 14.dp),
        ) {
          repeat(episodes.size) { i ->
            Box(
              Modifier.padding(horizontal = 3.dp)
                .size(if (i == pager.currentPage) 8.dp else 6.dp)
                .clip(CircleShape)
                .background(
                  if (i == pager.currentPage) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                ),
            )
          }
        }
      }
    }
  }
}

/** One cassette: coloured label with the show and episode, two reels, and the plate below. */
@Composable
private fun Tape(show: String, title: String, label: Color, angle: Float, onClick: () -> Unit) {
  val body = MaterialTheme.colorScheme.surfaceContainerHighest
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(176.dp)
        .clip(RoundedCornerShape(22.dp))
        .background(body)
        .clickable(onClick = onClick),
  ) {
    // Label
    Box(
      modifier =
        Modifier.align(Alignment.TopCenter)
          .padding(top = 12.dp, start = 14.dp, end = 14.dp)
          .fillMaxWidth()
          .height(118.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(label),
    ) {
      Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
        Text(
          show,
          color = Color(0xFF1D1B22),
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          title,
          color = Color(0xFF1D1B22).copy(alpha = 0.75f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          style = MaterialTheme.typography.bodySmall,
        )
      }
      // Reel window
      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(bottom = 8.dp, start = 12.dp, end = 12.dp)
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF1B1722)),
      ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
          val r = size.height * 0.42f
          listOf(size.width * 0.2f, size.width * 0.8f).forEach { cx ->
            val c = androidx.compose.ui.geometry.Offset(cx, size.height / 2f)
            drawCircle(Color(0xFF6E5F45), r, c)
            rotate(angle, c) {
              drawCircle(Color(0xFFEDE7D8), r * 0.55f, c)
              drawCircle(Color(0xFF1B1722), r * 0.18f, c)
              repeat(3) { k ->
                val a = Math.toRadians((k * 120.0) - 90.0)
                drawLine(
                  Color(0xFF1B1722),
                  c,
                  androidx.compose.ui.geometry.Offset(
                    c.x + (r * 0.5f * kotlin.math.cos(a)).toFloat(),
                    c.y + (r * 0.5f * kotlin.math.sin(a)).toFloat(),
                  ),
                  strokeWidth = r * 0.14f,
                )
              }
            }
          }
        }
      }
    }
    // Bottom plate with its two screws
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth(0.58f)
          .height(30.dp)
          .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
          .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
    ) {
      Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxSize(),
      ) {
        repeat(2) {
          Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
        }
      }
    }
  }
}

@Composable
private fun PodSkeleton() {
  Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
    repeat(3) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(Modifier.width(220.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
          Box(Modifier.width(140.dp).height(10.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
        }
      }
    }
  }
}

@Composable
private fun PodEmpty(failed: Boolean, onBrowse: () -> Unit, onRetry: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.fillMaxWidth()
        .padding(16.dp)
        .glassCard(RoundedCornerShape(24.dp))
        .padding(24.dp),
  ) {
    Icon(painterResource(R.drawable.radio), contentDescription = null, modifier = Modifier.size(40.dp))
    Spacer(Modifier.height(12.dp))
    Text(
      if (failed) "Couldn't load podcasts" else "Your podcasts will show up here",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      if (failed) "Check your connection and try again." else "Follow a few shows and new episodes, and the ones you've started, appear in this tab.",
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(14.dp))
    Text(
      if (failed) "Try again" else "Browse top podcasts",
      fontWeight = FontWeight.SemiBold,
      modifier =
        Modifier.glassCard(RoundedCornerShape(percent = 50))
          .clip(RoundedCornerShape(percent = 50))
          .clickable(onClick = if (failed) onRetry else onBrowse)
          .padding(horizontal = 24.dp, vertical = 10.dp),
    )
  }
}
