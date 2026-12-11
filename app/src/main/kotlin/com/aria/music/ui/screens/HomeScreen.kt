package com.aria.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aria.app.utils.hapticScrollEdge
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YTItem
import com.music.innertube.utils.completed
import com.music.innertube.utils.parseCookieString
import com.aria.music.LocalDatabase
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.constants.GridItemSize
import com.aria.music.constants.GridItemsSizeKey
import com.aria.music.constants.GridThumbnailHeight
import com.aria.music.constants.InnerTubeCookieKey
import com.aria.music.constants.ListItemHeight
import com.aria.music.constants.ListThumbnailSize
import com.aria.music.constants.RandomizeHomeOrderKey
import com.aria.music.constants.ShowHomeCommunityKey
import com.aria.music.constants.ShowHomeHeroCarouselKey
import com.aria.music.constants.ShowHomeMoodAndGenresKey
import com.aria.music.constants.ShowSpeedDialKey
import com.aria.music.constants.SmallGridThumbnailHeight
import com.aria.music.constants.ThumbnailCornerRadius
import com.aria.music.db.entities.Album
import com.aria.music.db.entities.Artist
import com.aria.music.db.entities.LocalItem
import com.aria.music.db.entities.Playlist
import com.aria.music.db.entities.PlaylistEntity
import com.aria.music.db.entities.PlaylistSongMap
import com.aria.music.db.entities.Song
import com.aria.music.extensions.toMediaItem
import com.aria.music.models.toMediaMetadata
import com.aria.music.playback.queues.ListQueue
import com.aria.music.playback.queues.YouTubeQueue
import com.aria.music.ui.component.AlbumGridItem
import com.aria.music.ui.component.ArtistGridItem
import com.aria.music.ui.component.ChipsRow
import com.aria.music.ui.component.DiscCarousel
import com.aria.music.ui.component.DiscItem
import com.aria.music.ui.component.MusicVideoCard
import com.aria.music.ui.component.SpotifyCoverTile
import com.aria.music.ui.component.HomeShortcutTile
import com.aria.music.ui.component.LocalBottomSheetPageState
import com.aria.music.ui.component.LocalMenuState
import com.aria.music.ui.component.NavigationTitle
import com.aria.music.ui.component.PlaylistGridItem
import com.aria.music.ui.component.SongGridItem
import com.aria.music.ui.component.SongListItem
import com.aria.music.ui.component.YouTubeGridItem
import com.aria.music.ui.component.YouTubeListItem
import com.aria.music.ui.component.podcastHome
import com.aria.music.ui.component.rememberEpisodesInProgress
import com.aria.music.ui.component.shimmer.GridItemPlaceHolder
import com.aria.music.ui.component.shimmer.ShimmerHost
import com.aria.music.ui.component.shimmer.TextPlaceholder
import com.aria.music.ui.menu.AlbumMenu
import com.aria.music.ui.menu.ArtistMenu
import com.aria.music.ui.menu.SongMenu
import com.aria.music.ui.menu.YouTubeAlbumMenu
import com.aria.music.ui.menu.YouTubeArtistMenu
import com.aria.music.ui.menu.YouTubePlaylistMenu
import com.aria.music.ui.menu.YouTubeSongMenu
import com.aria.music.ui.utils.SnapLayoutInfoProvider
import com.aria.music.ui.utils.resize
import com.aria.music.utils.rememberEnumPreference
import com.aria.music.utils.rememberPreference
import com.aria.music.viewmodels.CommunityPlaylistItem
import com.aria.music.viewmodels.HomeViewModel
import android.net.Uri
import com.aria.music.ui.component.SpotifyConnectCard
import com.aria.music.ui.component.SpotifyHomeRowContent
import com.aria.music.viewmodels.SpotifyHomeTile
import com.aria.music.viewmodels.SpotifyHomeRow
import com.aria.music.ui.component.glassCard
import com.aria.music.viewmodels.SpotifyHomeViewModel
import com.aria.music.viewmodels.PodcastsViewModel
import kotlin.math.min
import kotlin.random.Random

/** The Wrapped window: monthly on days 1-5, yearly through January; hidden once it has been made. */
@Composable
private fun WrappedWindowCard(navController: NavController, modifier: Modifier = Modifier) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val today = remember { java.time.LocalDate.now() }
  val made =
    remember {
      context
        .getSharedPreferences("aria_wrapped", android.content.Context.MODE_PRIVATE)
        .getStringSet("made", emptySet())
        .orEmpty()
    }
  val locale = java.util.Locale.ENGLISH
  val yearly = today.monthValue == 1 && "Y-${today.year - 1}" !in made
  val prevMonth = java.time.YearMonth.from(today).minusMonths(1)
  val monthly = today.dayOfMonth <= 5 && "M-$prevMonth" !in made
  if (!yearly && !monthly) return
  val eyebrow = if (yearly) "ARIA WRAPPED" else "MONTHLY WRAPPED"
  val headline =
    if (yearly) "Your ${today.year - 1} is ready"
    else
      "${prevMonth.month.getDisplayName(java.time.format.TextStyle.FULL, locale)} ${prevMonth.year}"
  val sub =
    if (yearly) "Make it any time until 31 January. After that it stays on Stats to view and share."
    else
      "Open until 5 ${today.month.getDisplayName(java.time.format.TextStyle.FULL, locale)}. After that it stays on Stats."
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(MaterialTheme.colorScheme.primaryContainer)
        .clickable { navController.navigate("wrapped") }
        .padding(16.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        eyebrow,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        fontWeight = FontWeight.Bold,
      )
      Text(
        headline,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
      Text(
        sub,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
      )
    }
    Spacer(Modifier.width(12.dp))
    Text(
      if (yearly) "Open Wrapped" else "Open",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onPrimary,
      modifier =
        Modifier.clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary)
          .padding(horizontal = 16.dp, vertical = 10.dp),
    )
  }
}

@Composable
private fun LearningTasteCard(day: Int, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(14.dp),
  ) {
    Text(
      "Learning your taste, day ${day.coerceAtMost(7)} of 7",
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
    )
    Text(
      "Your top tracks sharpen as you listen. After day 7 they are built from everything you play.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@OptIn(
  ExperimentalFoundationApi::class,
  ExperimentalMaterial3Api::class,
)
@Composable
fun HomeScreen(
  navController: NavController,
  snackbarHostState: SnackbarHostState,
  viewModel: HomeViewModel = hiltViewModel(),
  spotifyViewModel: SpotifyHomeViewModel = hiltViewModel(),
) {
  val menuState = LocalMenuState.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val haptic = LocalHapticFeedback.current

  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
  val heroSongs by viewModel.heroSongs.collectAsState()
  val learningDay by viewModel.learningDay.collectAsState()
  val isRefreshing by viewModel.isRefreshing.collectAsState()
  val (homeLayoutRaw) = rememberPreference(com.aria.music.constants.HomeLayoutKey, "")
  val pullRefreshState = rememberPullToRefreshState()
  val lazyListState = rememberLazyListState()

  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()
  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      lazyListState.animateScrollToItem(0)
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }

  NetworkReload(onReload = viewModel::refresh)

  val rows = rememberHomeRows(navController, snackbarHostState, viewModel, spotifyViewModel)
  // Customise Home: which rows show and in what order. The Disc Carousel is row "disc".
  val layout = remember(homeLayoutRaw) { HomeLayout.parse(homeLayoutRaw) }
  val enabled = remember(layout) { layout.filter { it.enabled }.map { it.id }.toSet() }
  val order = remember(layout) { layout.mapIndexed { i, e -> e.id to i }.toMap() }
  val orderedIds =
    remember(layout) { layout.filter { it.enabled }.map { it.id } }

  PullToRefreshBox(
    state = pullRefreshState,
    isRefreshing = isRefreshing,
    onRefresh = {
      viewModel.refresh()
      spotifyViewModel.refresh()
    },
    indicator = {
      com.aria.music.ui.component.AriaLoadingIndicator(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
      )
    },
  ) {
    LazyColumn(
      state = lazyListState,
      modifier = Modifier.hapticScrollEdge(lazyListState),
      contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
    ) {
      item(key = "wrapped_window") { WrappedWindowCard(navController, Modifier.animateItem()) }

      orderedIds.forEach { id ->
        if (id == "disc") {
          val songs = heroSongs.take(10)
          if (songs.isNotEmpty()) {
            item(key = "hero_carousel") {
              val discItems =
                remember(songs) {
                  songs.map { s ->
                    DiscItem(
                      id = s.id,
                      title = s.title,
                      subtitle = s.artists.joinToString { it.name },
                      thumbnailUrl = s.thumbnail,
                    )
                  }
                }
              DiscCarousel(
                items = discItems,
                playingId = mediaMetadata?.id,
                isPlaying = isPlaying,
                onPlay = { disc ->
                  val songItem = songs.firstOrNull { it.id == disc.id } ?: return@DiscCarousel
                  // The disc only ever starts its song; it never pauses anything.
                  if (disc.id == mediaMetadata?.id) {
                    if (!isPlaying) playerConnection.togglePlayPause()
                  } else {
                    playerConnection.playQueue(YouTubeQueue.radio(songItem.toMediaMetadata()))
                  }
                },
                onLongPress = { disc ->
                  val songItem = songs.firstOrNull { it.id == disc.id } ?: return@DiscCarousel
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  menuState.show {
                    YouTubeSongMenu(
                      song = songItem,
                      navController = navController,
                      onDismiss = menuState::dismiss,
                    )
                  }
                },
                modifier =
                  Modifier.padding(top = 8.dp, start = 12.dp, end = 12.dp)
                    .animateItem()
                    .glassCard(RoundedCornerShape(32.dp)),
              )
            }
          }
        } else {
          val row = rows.firstOrNull { it.id == id } ?: return@forEach
          val showLearning = id == "top_tracks" && learningDay <= 7
          if (row.entries.isEmpty() && !showLearning) return@forEach
          item(key = "${id}_title") {
            HomeRowTitle(
              title = row.title,
              subtitle = row.subtitle,
              onPlayAll = row.playAll.takeIf { row.entries.isNotEmpty() },
              onSeeMore =
                if (row.entries.isNotEmpty()) {
                  { navController.navigate("home_row/$id") }
                } else null,
              modifier = Modifier.animateItem(),
            )
          }
          if (showLearning) {
            item(key = "${id}_learning") { LearningTasteCard(learningDay, Modifier.animateItem()) }
          }
          if (row.entries.isNotEmpty()) {
            item(key = "${id}_body") {
              HomeRowBody(row, row.entries.take(row.homeLimit), Modifier.animateItem())
            }
          }
        }
      }
      item(key = "home_end") { Spacer(Modifier.height(16.dp)) }
    }
  }
}
