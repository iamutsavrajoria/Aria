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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun NavController.navigateToPlaylistItem(playlist: PlaylistItem) {
  when (val playlistId = playlist.id.removePrefix("VL")) {
    "LM" -> navigate("auto_playlist/liked")
    "SE" -> navigate("auto_playlist/downloaded")
    else -> navigate("online_playlist/$playlistId")
  }
}

private const val HomeShortcutCount = 8
private const val HomeSimilarSectionLimit = 2
/** Songs from which a section of songs shows as a list rather than covers. */
private const val HomeSongListMinSongs = 4

/** YouTube Music sections shown before the personal ones, as at the top of its own Home. */
private const val HomeLeadingYouTubeSections = 3

sealed class HomeSection(val id: String, val baseWeight: Int) {
  data object Shortcuts : HomeSection("shortcuts", 100)

  data object HeroCarousel : HomeSection("hero_carousel", 90)

  data object MadeForYou : HomeSection("made_for_you", 80)

  data object AccountPlaylists : HomeSection("account_playlists", 40)

  data object ForgottenFavorites : HomeSection("forgotten_favorites", 30)

  data object FromTheCommunity : HomeSection("from_the_community", 20)

  data class SimilarRecommendation(val index: Int) :
    HomeSection("similar_recommendation_$index", 10)

  data class HomePageSection(val index: Int) : HomeSection("home_page_section_$index", 10)

  data object MoodAndGenres : HomeSection("mood_and_genres", 5)

  /** A Spotify-powered row (see SpotifyHomeViewModel). */
  data class SpotifyRow(val index: Int) : HomeSection("spotify_row_$index", 50)

  data object SpotifyConnect : HomeSection("spotify_connect", 50)

  data object TopArtists : HomeSection("top_artists", 50)

  data object MusicVideos : HomeSection("music_videos", 50)

  data object TopTracks : HomeSection("top_tracks", 50)
}

@Composable
fun CommunityPlaylistCard(
  item: CommunityPlaylistItem,
  onClick: () -> Unit,
  onSongClick: (SongItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val database = LocalDatabase.current
  val playerConnection = LocalPlayerConnection.current
  val scope = rememberCoroutineScope()
  val isDark = isSystemInDarkTheme()

  val containerColor =
    if (isDark) {
      MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

  val dbPlaylist by database.playlistByBrowseId(item.playlist.id).collectAsState(initial = null)
  val isBookmarked = dbPlaylist?.playlist?.bookmarkedAt != null

  Card(
    modifier = modifier.width(320.dp).height(420.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    shape = RoundedCornerShape(28.dp),
    onClick = onClick,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(modifier = Modifier.size(100.dp).clip(RoundedCornerShape(12.dp))) {
          Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f)) {
              AsyncImage(
                model = item.songs.getOrNull(0)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
              AsyncImage(
                model = item.songs.getOrNull(1)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
            }
            Row(modifier = Modifier.weight(1f)) {
              AsyncImage(
                model = item.songs.getOrNull(2)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
              AsyncImage(
                model = item.songs.getOrNull(3)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
          Text(
            text = item.playlist.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = item.playlist.author?.name ?: "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
          )
        }
      }

      Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp)) {
        item.songs.take(3).forEach { song ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = { onSongClick(song) }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AsyncImage(
              model = song.thumbnail.resize(544, 544),
              contentDescription = null,
              modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
              contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = song.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              )
              Text(
                text = song.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
      ) {
        IconButton(
          onClick = {
            item.playlist.playEndpoint?.let { playerConnection?.playQueue(YouTubeQueue(it)) }
          },
          modifier =
            Modifier.size(48.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_widget_play),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.surface,
            modifier = Modifier.size(24.dp),
          )
        }

        IconButton(
          onClick = {
            item.playlist.radioEndpoint?.let { playerConnection?.playQueue(YouTubeQueue(it)) }
          },
          modifier =
            Modifier.size(48.dp)
              .background(
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                CircleShape,
              ),
        ) {
          Icon(
            painter = painterResource(R.drawable.radio),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }

        IconButton(
          onClick = {
            scope.launch(Dispatchers.IO) {
              if (dbPlaylist?.playlist == null) {
                database.transaction {
                  val playlistEntity =
                    PlaylistEntity(
                        name = item.playlist.title,
                        browseId = item.playlist.id,
                        thumbnailUrl = item.playlist.thumbnail,
                        remoteSongCount =
                          item.playlist.songCountText?.split(" ")?.firstOrNull()?.toIntOrNull(),
                        playEndpointParams = item.playlist.playEndpoint?.params,
                        shuffleEndpointParams = item.playlist.shuffleEndpoint?.params,
                        radioEndpointParams = item.playlist.radioEndpoint?.params,
                      )
                      .toggleLike()
                  insert(playlistEntity)
                  scope.launch(Dispatchers.IO) {
                    item.songs
                      .ifEmpty {
                        YouTube.playlist(item.playlist.id).completed().getOrNull()?.songs.orEmpty()
                      }
                      .map { it.toMediaMetadata() }
                      .onEach(::insert)
                      .mapIndexed { index, song ->
                        PlaylistSongMap(
                          songId = song.id,
                          playlistId = playlistEntity.id,
                          position = index,
                          setVideoId = song.setVideoId,
                        )
                      }
                      .forEach(::insert)
                  }
                }
              } else {
                database.transaction {
                  val currentPlaylist = dbPlaylist!!.playlist
                  update(currentPlaylist.toggleLike())
                }
              }
            }
          },
          modifier =
            Modifier.size(48.dp)
              .background(
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                CircleShape,
              ),
        ) {
          Icon(
            painter =
              painterResource(
                if (isBookmarked) R.drawable.library_add_check else R.drawable.library_add,
              ),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }
  }
}

@OptIn(
  ExperimentalFoundationApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun HomeScreen(
  navController: NavController,
  snackbarHostState: SnackbarHostState,
  viewModel: HomeViewModel = hiltViewModel(),
  spotifyViewModel: SpotifyHomeViewModel = hiltViewModel(),
) {
  val menuState = LocalMenuState.current
  val bottomSheetPageState = LocalBottomSheetPageState.current
  val database = LocalDatabase.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val haptic = LocalHapticFeedback.current

  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

  val quickPicks by viewModel.quickPicks.collectAsState()
  val heroSongs by viewModel.heroSongs.collectAsState()
  val spotifyRows by spotifyViewModel.rows.collectAsState()
  val spotifyLoggedIn by spotifyViewModel.isLoggedIn.collectAsState()
  val spotifyResolvingId by spotifyViewModel.resolvingId.collectAsState()
  // With Spotify rows available, the main Home shows them instead of YouTube Music's feed.
  val spotifyActive = spotifyRows.isNotEmpty()
  val aiRecommendedPlaylist by viewModel.aiRecommendedPlaylist.collectAsState()
  val forgottenFavorites by viewModel.forgottenFavorites.collectAsState()
  val similarRecommendations by viewModel.similarRecommendations.collectAsState()
  val accountPlaylists by viewModel.accountPlaylists.collectAsState()
  val homePage by viewModel.homePage.collectAsState()
  val explorePage by viewModel.explorePage.collectAsState()
  val dailyDiscover by viewModel.dailyDiscover.collectAsState()
  val communityPlaylists by viewModel.communityPlaylists.collectAsState()
  val musicVideos by viewModel.musicVideos.collectAsState()
  val topLocalArtists by viewModel.topLocalArtists.collectAsState()
  val topLocalSongs by viewModel.topLocalSongs.collectAsState()
  // Spotify's recommendations and top artists are merged into Aria's own rows below.
  val spotifyRecommended =
    remember(spotifyRows) {
      spotifyRows.firstOrNull { it.kind == SpotifyHomeRow.Kind.RECOMMENDED }?.tracks.orEmpty()
    }
  // Top artists come from what you actually play in Aria, not from Spotify's recent likes.
  val mergedTopArtists =
    remember(topLocalArtists) {
      topLocalArtists
        .map {
          SpotifyHomeTile.Artist(id = "local:" + it.id, title = it.title, imageUrl = it.thumbnailUrl)
        }
        .distinctBy { it.title.trim().lowercase() }
        .take(20)
    }

  val allLocalItems by viewModel.allLocalItems.collectAsState()
  val allYtItems by viewModel.allYtItems.collectAsState()
  val speedDialItems by viewModel.speedDialItems.collectAsState()
  val selectedChip by viewModel.selectedChip.collectAsState()

  val isLoading: Boolean by viewModel.isLoading.collectAsState()
  val isMoodAndGenresLoading = isLoading && explorePage?.moodAndGenres == null
  val isRefreshing by viewModel.isRefreshing.collectAsState()
  val isRandomizing by viewModel.isRandomizing.collectAsState()
  val pullRefreshState = rememberPullToRefreshState()

  val quickPicksLazyGridState = rememberLazyGridState()
  val forgottenFavoritesLazyGridState = rememberLazyGridState()

  val accountName by viewModel.accountName.collectAsState()
  val accountImageUrl by viewModel.accountImageUrl.collectAsState()
  val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
  // Order is fixed: Customise Home decides what shows and where. Nothing is shuffled.
  val randomizeHomeOrder = false
  val (homeLayoutRaw) = rememberPreference(com.aria.music.constants.HomeLayoutKey, "")
  val (homeSource, setHomeSource) = rememberPreference(com.aria.music.constants.HomeSourceKey, "all")
  val (showSpeedDial) = rememberPreference(ShowSpeedDialKey, true)
  val showHeroCarousel = true
  val showCommunity = true
  val showMoodAndGenres = true

  val isLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
  val url = if (isLoggedIn) accountImageUrl else null

  val scope = rememberCoroutineScope()

  var randomizeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

  val lazylistState = rememberLazyListState()
  val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
  val currentGridHeight =
    if (gridItemSize == GridItemSize.BIG) GridThumbnailHeight else SmallGridThumbnailHeight
  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

  var randomSeed by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(isRefreshing) {
    if (isRefreshing) {
      randomSeed = System.currentTimeMillis()
    }
  }

  val foundInSettings = stringResource(R.string.found_in_settings_content)

  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      lazylistState.animateScrollToItem(0)
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }

  LaunchedEffect(Unit) {
    snapshotFlow { lazylistState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
      .collect { lastVisibleIndex ->
        val len = lazylistState.layoutInfo.totalItemsCount
        if (lastVisibleIndex != null && lastVisibleIndex >= len - 3) {
          // Read live values: this collector starts once and would otherwise keep stale ones.
          val spotifyShown =
            spotifyViewModel.rows.value.isNotEmpty() && viewModel.selectedChip.value == null
          if (!spotifyShown) {
            viewModel.loadMoreYouTubeItems(homePage?.continuation)
          }
        }
      }
  }

  NetworkReload(onReload = viewModel::refresh)

  if (selectedChip != null) {
    BackHandler { viewModel.toggleChip(selectedChip) }
  }

  val localGridItem: @Composable (LocalItem) -> Unit = {
    when (it) {
      is Song ->
        SongGridItem(
          song = it,
          modifier =
            Modifier.fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (it.id == mediaMetadata?.id) {
                    playerConnection.togglePlayPause()
                  } else {
                    playerConnection.playQueue(
                      YouTubeQueue.radio(it.toMediaMetadata()),
                    )
                  }
                },
                onLongClick = {
                  haptic.performHapticFeedback(
                    HapticFeedbackType.LongPress,
                  )
                  menuState.show {
                    SongMenu(
                      originalSong = it,
                      navController = navController,
                      onDismiss = menuState::dismiss,
                    )
                  }
                },
              ),
          isActive = it.id == mediaMetadata?.id,
          isPlaying = isPlaying,
        )
      is Album ->
        AlbumGridItem(
          album = it,
          isActive = it.id == mediaMetadata?.album?.id,
          isPlaying = isPlaying,
          coroutineScope = scope,
          modifier =
            Modifier.fillMaxWidth()
              .combinedClickable(
                onClick = { navController.navigate("album/${it.id}") },
                onLongClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  menuState.show {
                    AlbumMenu(
                      originalAlbum = it,
                      navController = navController,
                      onDismiss = menuState::dismiss,
                    )
                  }
                },
              ),
        )
      is Artist ->
        ArtistGridItem(
          artist = it,
          modifier =
            Modifier.fillMaxWidth()
              .combinedClickable(
                onClick = { navController.navigate("artist/${it.id}") },
                onLongClick = {
                  haptic.performHapticFeedback(
                    HapticFeedbackType.LongPress,
                  )
                  menuState.show {
                    ArtistMenu(
                      originalArtist = it,
                      coroutineScope = scope,
                      onDismiss = menuState::dismiss,
                    )
                  }
                },
              ),
        )
      is Playlist -> {}
    }
  }

  val openYtItem: (YTItem) -> Unit = { item ->
    when (item) {
      is SongItem ->
        playerConnection.playQueue(
          YouTubeQueue(item.endpoint ?: WatchEndpoint(videoId = item.id), item.toMediaMetadata()),
        )
      is AlbumItem -> navController.navigate("album/${item.id}")
      is ArtistItem -> navController.navigate("artist/${item.id}")
      is PlaylistItem -> navController.navigateToPlaylistItem(item)
    }
  }

  val showYtItemMenu: (YTItem) -> Unit = { item ->
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    menuState.show {
      when (item) {
        is SongItem ->
          YouTubeSongMenu(
            song = item,
            navController = navController,
            onDismiss = menuState::dismiss,
          )
        is AlbumItem ->
          YouTubeAlbumMenu(
            albumItem = item,
            navController = navController,
            onDismiss = menuState::dismiss,
          )
        is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = menuState::dismiss)
        is PlaylistItem ->
          YouTubePlaylistMenu(
            playlist = item,
            coroutineScope = scope,
            onDismiss = menuState::dismiss,
          )
      }
    }
  }

  val surpriseMe: () -> Unit = {
    if (isRandomizing) {
      randomizeJob?.cancel()
    } else {
      randomizeJob = scope.launch { viewModel.getRandomItem()?.let(openYtItem) }
    }
  }

  val ytGridItem: @Composable (YTItem) -> Unit = { item ->
    YouTubeGridItem(
      item = item,
      isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
      isPlaying = isPlaying,
      coroutineScope = scope,
      thumbnailRatio = 1f,
      forceCrop = true,
      modifier =
        Modifier.combinedClickable(
          onClick = { openYtItem(item) },
          onLongClick = { showYtItemMenu(item) },
        ),
    )
  }

  val isPodcastPage =
    selectedChip != null &&
      (selectedChip?.title?.contains("podcast", ignoreCase = true) == true ||
        homePage?.sections?.any { section ->
          section.items.any {
            (it is SongItem && it.isPodcastEpisode) || (it is PlaylistItem && it.isPodcast)
          }
        } == true)

  val homeSections =
    remember(
      randomizeHomeOrder,
      randomSeed,
      showSpeedDial,
      showHeroCarousel,
      showCommunity,
      showMoodAndGenres,
      speedDialItems,
      heroSongs,
      dailyDiscover,
      accountPlaylists,
      forgottenFavorites,
      communityPlaylists,
      similarRecommendations,
      homePage?.sections,
      explorePage?.moodAndGenres,
      aiRecommendedPlaylist,
      isPodcastPage,
      selectedChip,
      spotifyRows,
      spotifyLoggedIn,
      musicVideos,
      mergedTopArtists,
      spotifyRecommended,
      topLocalSongs,
      homeLayoutRaw,
      homeSource,
    ) {
      val list = mutableListOf<HomeSection>()

      if (isPodcastPage) {
        // Exclude hero carousel banner, speed dial, keep listening, and all music sections.
        // Only keep home page sections that contain podcast items.
        homePage?.sections?.indices?.forEach { i ->
          val section = homePage?.sections?.getOrNull(i)
          val hasPodcastItems =
            section?.items?.any {
              (it is SongItem && it.isPodcastEpisode) || (it is PlaylistItem && it.isPodcast)
            } == true
          if (hasPodcastItems) {
            list.add(HomeSection.HomePageSection(i))
          }
        }
        return@remember list
      }

      // A selected chip shows only that chip's content; the personal sections live on the main
      // Home.
      if (selectedChip == null) {
        if (showHeroCarousel && heroSongs.isNotEmpty()) list.add(HomeSection.HeroCarousel)
        if (
          dailyDiscover?.isNotEmpty() == true ||
            aiRecommendedPlaylist?.second?.isNotEmpty() == true ||
            spotifyRecommended.isNotEmpty()
        )
          list.add(HomeSection.MadeForYou)
        if (topLocalSongs.size >= 3) list.add(HomeSection.TopTracks)
        if (mergedTopArtists.isNotEmpty()) list.add(HomeSection.TopArtists)
        if (musicVideos.isNotEmpty()) list.add(HomeSection.MusicVideos)
        if (forgottenFavorites?.isNotEmpty() == true) list.add(HomeSection.ForgottenFavorites)
        if (spotifyActive) {
          spotifyRows.forEachIndexed { i, row ->
            val merged =
              row.kind == SpotifyHomeRow.Kind.RECOMMENDED ||
                row.kind == SpotifyHomeRow.Kind.TOP_ARTISTS ||
                row.kind == SpotifyHomeRow.Kind.TOP_TRACKS ||
                row.title.contains("song mixes", ignoreCase = true)
            if (!merged) list.add(HomeSection.SpotifyRow(i))
          }
        } else if (spotifyLoggedIn == false) {
          list.add(HomeSection.SpotifyConnect)
        }
        // YouTube Music rows always sit between the Spotify ones, so Home is a mix of both.
        if (accountPlaylists?.isNotEmpty() == true) list.add(HomeSection.AccountPlaylists)
        if (showCommunity && communityPlaylists?.isNotEmpty() == true)
          list.add(HomeSection.FromTheCommunity)
        val similarLimit = if (spotifyActive) 3 else HomeSimilarSectionLimit
        similarRecommendations?.indices?.take(similarLimit)?.forEach { i ->
          list.add(HomeSection.SimilarRecommendation(i))
        }
        if (showMoodAndGenres && explorePage?.moodAndGenres != null)
          list.add(HomeSection.MoodAndGenres)
      }

      if (spotifyActive && selectedChip == null) {
        // Keep only YouTube Music's "Quick picks" style section from its feed.
        val sections = homePage?.sections.orEmpty()
        val quickPickIndex =
          sections
            .indexOfFirst { section ->
              val title = section.title.lowercase()
              "quick picks" in title || "keep listening" in title
            }
            .takeIf { it >= 0 } ?: if (sections.isNotEmpty()) 0 else -1
        if (quickPickIndex >= 0 && !sections[quickPickIndex].isStationListenTogether) {
          list.add(HomeSection.HomePageSection(quickPickIndex))
        }
        // Plus a few more of YouTube Music's own sections further down.
        sections.indices
          .filter { i ->
            val section = sections[i]
            i != quickPickIndex &&
              !section.isStationListenTogether &&
              !section.title.contains("song mixes", ignoreCase = true) &&
              section.items.none {
                (it is SongItem && it.isPodcastEpisode) || (it is PlaylistItem && it.isPodcast)
              }
          }
          .take(4)
          .forEach { list.add(HomeSection.HomePageSection(it)) }
      } else {
        homePage?.sections?.indices?.forEach { i ->
          val section = homePage?.sections?.getOrNull(i)
          if (
            section != null &&
              !section.isStationListenTogether &&
              !section.title.contains("song mixes", ignoreCase = true)
          ) {
            list.add(HomeSection.HomePageSection(i))
          }
        }
      }

      // Shortcuts and the carousel stay on top, and the YouTube Music sections stay last because
      // they keep loading more as you scroll; only the personal sections in between are ordered.
      val middleOrder =
        if (randomizeHomeOrder) {
          list.associateWith { section ->
            Random(randomSeed + section.id.hashCode()).nextInt(0, 1000)
          }
        } else {
          list.associateWith { section ->
            when (section) {
              HomeSection.MadeForYou -> 900
              HomeSection.TopArtists -> 850
              HomeSection.MusicVideos -> 750
              HomeSection.AccountPlaylists -> 800
              HomeSection.FromTheCommunity -> 700
              is HomeSection.SimilarRecommendation -> 600 - section.index
              HomeSection.ForgottenFavorites -> 500
              HomeSection.MoodAndGenres -> 400
              else -> 0
            }
          }
        }

      // As on YouTube Music, its first sections ("Listen again", "Quick picks", ...) come right
      // after the shortcuts; the personal sections follow, then the rest of YouTube Music's, which
      // keep loading as you scroll.
      // Spotify rows interleave with Aria's own: Quick picks, Recommended, Spotify's mixes,
      // Aria's Made for you, Top tracks, more Spotify feed, playlists, artists, releases...
      fun spotifyWeight(index: Int): Int {
        val row = spotifyRows.getOrNull(index) ?: return 0
        val feedIndex =
          spotifyRows.take(index + 1).count { it.kind == SpotifyHomeRow.Kind.FEED } - 1
        return when (row.kind) {
          SpotifyHomeRow.Kind.RECOMMENDED -> 9000
          SpotifyHomeRow.Kind.TOP_TRACKS -> 8700
          SpotifyHomeRow.Kind.PLAYLISTS -> 8500
          SpotifyHomeRow.Kind.TOP_ARTISTS -> 8300
          SpotifyHomeRow.Kind.NEW_RELEASES -> 8100
          SpotifyHomeRow.Kind.FEED ->
            if (feedIndex < 4) 8900 - 200 * feedIndex else 8000 - feedIndex
        }
      }

      val leadYouTubeSection = list.firstOrNull { it is HomeSection.HomePageSection }
      val sortedSections = list.sortedByDescending { section ->
        when (section) {
          HomeSection.HeroCarousel -> 20000
          HomeSection.Shortcuts -> 19000
          HomeSection.SpotifyConnect -> 15000
          is HomeSection.SpotifyRow -> spotifyWeight(section.index)
          HomeSection.MadeForYou -> if (spotifyActive && selectedChip == null) 9000 else 1900
          HomeSection.TopTracks -> if (spotifyActive && selectedChip == null) 8800 else 1880
          HomeSection.AccountPlaylists -> if (spotifyActive && selectedChip == null) 8600 else 800
          HomeSection.FromTheCommunity -> if (spotifyActive && selectedChip == null) 7800 else 700
          HomeSection.MoodAndGenres -> if (spotifyActive && selectedChip == null) 7500 else 400
          is HomeSection.SimilarRecommendation ->
            if (spotifyActive && selectedChip == null) 8850 - 400 * section.index
            else 600 - section.index
          HomeSection.TopArtists -> if (spotifyActive && selectedChip == null) 8300 else 1850
          HomeSection.MusicVideos -> if (spotifyActive && selectedChip == null) 8200 else 1800
          is HomeSection.HomePageSection ->
            if (spotifyActive && selectedChip == null) {
              // Quick picks near the top; the other YouTube Music sections after the personal rows.
              if (section == leadYouTubeSection) 10000 else 7000 - section.index
            } else if (section.index < HomeLeadingYouTubeSections) 10000 - section.index
            else -section.index
          else -> 1000 + (middleOrder[section] ?: 0)
        }
      }

      if (selectedChip != null) {
        sortedSections
      } else {
        val cfg = HomeLayout.parse(homeLayoutRaw)
        val order = cfg.mapIndexed { i, e -> e.id to i }.toMap()
        val enabled = cfg.filter { it.enabled }.map { it.id }.toSet()
        // YouTube Music's own sections: name each one's Home row. Sections that fit no row become
        // "Recommended For You (Playlists)" (the first two) or "More from YouTube Music".
        val ytGroups = HashMap<Int, String>()
        var recPlaylistCount = 0
        homePage?.sections?.forEachIndexed { i, sec ->
          val t = sec.title.lowercase()
          ytGroups[i] =
            when {
              "listen again" in t || "keep listening" in t || "quick picks" in t -> "keep_listening"
              "mix" in t || "radio" in t || "station" in t -> "mfy_youtube"
              "new release" in t || "new this" in t || "just in" in t || "new album" in t ->
                "new_releases"
              "video" in t -> "music_videos"
              "artist" in t || "fans" in t || "similar" in t -> "discover_artists"
              "community" in t -> "community"
              "chart" in t || "trending" in t || "top " in t || "popular" in t -> "more_youtube"
              recPlaylistCount++ < 2 -> "rec_playlists"
              else -> "more_youtube"
            }
        }
        fun groupOf(section: HomeSection): String? =
          when (section) {
            HomeSection.HeroCarousel -> "disc"
            HomeSection.Shortcuts -> "shortcuts"
            HomeSection.MadeForYou -> "rec_songs"
            HomeSection.TopTracks -> "top_tracks"
            HomeSection.TopArtists -> "top_artists"
            HomeSection.MusicVideos -> "music_videos"
            HomeSection.AccountPlaylists -> "your_playlists"
            HomeSection.FromTheCommunity -> "community"
            HomeSection.MoodAndGenres -> "mood"
            is HomeSection.SimilarRecommendation -> "discover_songs"
            HomeSection.ForgottenFavorites -> "forgotten"
            is HomeSection.SpotifyRow -> {
              val row = spotifyRows.getOrNull(section.index)
              val t = row?.title.orEmpty().lowercase()
              when {
                row?.kind == SpotifyHomeRow.Kind.PLAYLISTS -> "your_playlists"
                row?.kind == SpotifyHomeRow.Kind.NEW_RELEASES -> "new_releases"
                "mix" in t || "made for" in t || "daily" in t || "discover" in t ||
                  "radar" in t || "weekly" in t -> "mfy_spotify"
                else -> "more_spotify"
              }
            }
            is HomeSection.HomePageSection ->
              if (
                section == leadYouTubeSection ||
                  (!spotifyActive && section.index < HomeLeadingYouTubeSections)
              )
                "keep_listening"
              else ytGroups[section.index] ?: "more_youtube"
            else -> null // Connect-Spotify prompt and anything unknown always show
          }
        sortedSections
          .filter { section ->
            val g = groupOf(section) ?: return@filter true
            if (g !in enabled) return@filter false
            true
          }
          .sortedBy { section -> groupOf(section)?.let { order[it] } ?: -1 }
      }
    }

  LaunchedEffect(quickPicks) { quickPicksLazyGridState.scrollToItem(0) }

  LaunchedEffect(forgottenFavorites) { forgottenFavoritesLazyGridState.scrollToItem(0) }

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
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
      val horizontalLazyGridItemWidthFactor = if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
      val horizontalLazyGridItemWidth = maxWidth * horizontalLazyGridItemWidthFactor
      val quickPicksSnapLayoutInfoProvider =
        remember(quickPicksLazyGridState) {
          SnapLayoutInfoProvider(
            lazyGridState = quickPicksLazyGridState,
            positionInLayout = { layoutSize, itemSize ->
              (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
            },
          )
        }
      val forgottenFavoritesSnapLayoutInfoProvider =
        remember(forgottenFavoritesLazyGridState) {
          SnapLayoutInfoProvider(
            lazyGridState = forgottenFavoritesLazyGridState,
            positionInLayout = { layoutSize, itemSize ->
              (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
            },
          )
        }

      val episodesInProgress = rememberEpisodesInProgress(limit = 5)
      val podcastsViewModel: PodcastsViewModel = hiltViewModel()
      val followedPodcasts by podcastsViewModel.podcasts.collectAsState()
      val newEpisodes by podcastsViewModel.newEpisodes.collectAsState()
      LaunchedEffect(isPodcastPage, followedPodcasts) {
        if (isPodcastPage) podcastsViewModel.loadNewEpisodes()
      }

      LazyColumn(
        state = lazylistState,
        modifier = Modifier.hapticScrollEdge(lazylistState),
        contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
      ) {
        // No greeting header: Home opens on its filters, as YouTube Music does, with "Surprise me"
        // as the first of them.
        item(key = "home_chips") {
          ChipsRow(
            chips =
              homePage
                ?.chips
                ?.filter {
                  !it.title.equals("Uploaded", ignoreCase = true) &&
                    !it.title.contains("podcast", ignoreCase = true)
                }
                ?.map { it to it.title } ?: emptyList(),
            currentValue = selectedChip,
            onValueUpdate = { viewModel.toggleChip(it) },
            leading = {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(enabled = !isRandomizing, onClick = surpriseMe),
              ) {
                if (isRandomizing) {
                  com.aria.music.ui.component.AriaSpinner(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    painter = painterResource(R.drawable.shuffle),
                    contentDescription = stringResource(R.string.home_surprise_me),
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            },
          )
        }

        // The Podcast chip opens with the user's own podcasts; the music Home stays free of them.
        if (isPodcastPage) {
          podcastHome(
            followed = followedPodcasts,
            inProgress = episodesInProgress,
            newEpisodes = newEpisodes,
            navController = navController,
          )
        }

        if (isLoading && homePage?.chips.isNullOrEmpty()) {
          item(key = "chips_shimmer") {
            ShimmerHost {
              Row(
                modifier =
                  Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                repeat(5) {
                  TextPlaceholder(
                    height = 30.dp,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.width(72.dp),
                  )
                }
              }
            }
          }
        }

        homeSections.forEach { section ->
          when (section) {
            HomeSection.Shortcuts -> {
              item(key = "shortcuts") {
                val columns = if (maxWidth >= 600.dp) 4 else 2
                Column(
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                  modifier =
                    Modifier.fillMaxWidth()
                      .windowInsetsPadding(
                        WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
                      )
                      .padding(horizontal = 12.dp, vertical = 8.dp)
                      .animateItem(),
                ) {
                  speedDialItems.take(HomeShortcutCount).chunked(columns).forEach { rowItems ->
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      rowItems.forEach { item ->
                        val isPinned by
                          database.speedDialDao.isPinned(item.id).collectAsState(initial = false)
                        HomeShortcutTile(
                          item = item,
                          isPinned = isPinned,
                          isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
                          isPlaying = isPlaying,
                          modifier =
                            Modifier.weight(1f)
                              .clip(RoundedCornerShape(8.dp))
                              .combinedClickable(
                                onClick = { openYtItem(item) },
                                onLongClick = { showYtItemMenu(item) },
                              ),
                        )
                      }
                      repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                  }
                }
              }
            }
            HomeSection.MadeForYou -> {
              val spotifyRecommended =
                if (homeSource == "youtube") emptyList() else spotifyRecommended
              val discoverItems =
                if (homeSource == "spotify") emptyList()
                else dailyDiscover.orEmpty().map { it.recommendation }.distinctBy { it.id }
              val discoverSongs = discoverItems.filterIsInstance<SongItem>()
              val tastePlaylist = aiRecommendedPlaylist?.takeIf { it.second.isNotEmpty() }?.first
              val recommendedTitle = "Recommended For You"
              val playSpotifyAt: (Int) -> Unit = { index ->
                spotifyViewModel.playTracks(
                  title = recommendedTitle,
                  tracks = spotifyRecommended,
                  startIndex = index,
                  onQueueReady = { playerConnection.playQueue(it) },
                  onError = {
                    scope.launch {
                      val r =
                        snackbarHostState.showSnackbar(
                          "Couldn't find a playable version of this song",
                          actionLabel = "Try again",
                        )
                      if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                        spotifyViewModel.playTracks(
                          title = recommendedTitle,
                          tracks = spotifyRecommended,
                          startIndex = index,
                          onQueueReady = { playerConnection.playQueue(it) },
                          onError = {},
                        )
                      }
                    }
                  },
                )
              }
              // YouTube and Spotify picks take turns, with no label saying which is which.
              val mixed: List<Any> =
                buildList {
                  val max = maxOf(discoverItems.size, spotifyRecommended.size)
                  for (i in 0 until max) {
                    discoverItems.getOrNull(i)?.let { add(it) }
                    spotifyRecommended.getOrNull(i)?.let { add(i) }
                  }
                }
              item(key = "made_for_you_title") {
                NavigationTitle(
                  title = recommendedTitle,
                  onPlayAllClick =
                    when {
                      discoverSongs.isNotEmpty() -> {
                        {
                          playerConnection.playQueue(
                            ListQueue(
                              title = recommendedTitle,
                              items = discoverSongs.map { it.toMediaMetadata().toMediaItem() },
                            ),
                          )
                        }
                      }
                      spotifyRecommended.isNotEmpty() -> {
                        { playSpotifyAt(0) }
                      }
                      else -> null
                    },
                  modifier = Modifier.animateItem(),
                )
              }
              item(key = "made_for_you_list") {
                com.aria.music.ui.component.SnapLazyRow(
                  contentPadding =
                    WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                  modifier = Modifier.animateItem(),
                ) {
                  tastePlaylist?.let { playlist ->
                    item(key = "taste_playlist_${playlist.id}") {
                      PlaylistGridItem(
                        playlist = playlist,
                        modifier =
                          Modifier.combinedClickable(
                            onClick = { navController.navigate("local_playlist/${playlist.id}") },
                          ),
                      )
                    }
                  }
                  items(
                    mixed,
                    key = { entry ->
                      when (entry) {
                        is YTItem -> "yt_" + entry.id
                        else -> "sp_" + spotifyRecommended[entry as Int].id
                      }
                    },
                  ) { entry ->
                    if (entry is YTItem) {
                      ytGridItem(entry)
                    } else {
                      val index = entry as Int
                      SpotifyCoverTile(
                        tile = SpotifyHomeTile.Track(spotifyRecommended[index]),
                        onClick = { playSpotifyAt(index) },
                      )
                    }
                  }
                }
              }
            }
            HomeSection.TopTracks -> {
              item(key = "top_tracks_title") {
                NavigationTitle(
                  title = "Top Tracks",
                  onPlayAllClick = {
                    playerConnection.playQueue(
                      ListQueue(
                        title = "Top Tracks",
                        items = topLocalSongs.map { it.toMediaMetadata().toMediaItem() },
                      ),
                    )
                  },
                  modifier = Modifier.animateItem(),
                )
              }
              item(key = "top_tracks_list") {
                com.aria.music.ui.component.SnapLazyRow(
                  contentPadding =
                    WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                  modifier = Modifier.animateItem(),
                ) {
                  itemsIndexed(topLocalSongs.take(25), key = { _, song -> "tt_" + song.id }) { index, song ->
                    SongGridItem(
                      song = song,
                      isActive = song.id == mediaMetadata?.id,
                      isPlaying = isPlaying,
                      modifier =
                        Modifier.combinedClickable(
                          onClick = {
                            if (song.id == mediaMetadata?.id) {
                              playerConnection.togglePlayPause()
                            } else {
                              playerConnection.playQueue(
                                ListQueue(
                                  title = "Top Tracks",
                                  items = topLocalSongs.map { it.toMediaMetadata().toMediaItem() },
                                  startIndex = index,
                                ),
                              )
                            }
                          },
                        ),
                    )
                  }
                }
              }
            }
            HomeSection.TopArtists -> {
              item(key = "top_artists_title") {
                NavigationTitle(title = "Top Artists", modifier = Modifier.animateItem())
              }
              item(key = "top_artists_list") {
                com.aria.music.ui.component.SnapLazyRow(
                  contentPadding =
                    WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                  modifier = Modifier.animateItem(),
                ) {
                  items(mergedTopArtists, key = { it.key }) { tile ->
                    SpotifyCoverTile(
                      tile = tile,
                      onClick = {
                        if (tile.id.startsWith("local:")) {
                          navController.navigate("artist/${tile.id.removePrefix("local:")}")
                        } else {
                          spotifyViewModel.openArtist(
                            tile.title,
                            onFound = { navController.navigate("artist/$it") },
                            onError = {
                              scope.launch {
                                snackbarHostState.showSnackbar("Couldn't find this artist")
                              }
                            },
                          )
                        }
                      },
                    )
                  }
                }
              }
            }
            HomeSection.MusicVideos -> {
              item(key = "music_videos_title") {
                NavigationTitle(
                  title = "Music Videos",
                  onPlayAllClick = {
                    playerConnection.playQueue(
                      ListQueue(
                        title = "Music Videos",
                        items = musicVideos.map { it.toMediaMetadata().toMediaItem() },
                      ),
                    )
                  },
                  modifier = Modifier.animateItem(),
                )
              }
              item(key = "music_videos_list") {
                com.aria.music.ui.component.SnapLazyRow(
                  contentPadding =
                    WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                  modifier = Modifier.animateItem(),
                ) {
                  items(musicVideos, key = { "mv_" + it.id }) { video ->
                    MusicVideoCard(
                      video = video,
                      isActive = video.id == mediaMetadata?.id,
                      onClick = {
                        if (video.id == mediaMetadata?.id) {
                          playerConnection.togglePlayPause()
                        } else {
                          playerConnection.playQueue(YouTubeQueue.radio(video.toMediaMetadata()))
                        }
                      },
                      onLongClick = { showYtItemMenu(video) },
                    )
                  }
                }
              }
            }
            HomeSection.HeroCarousel -> {
              heroSongs
                .take(10)
                .takeIf { it.isNotEmpty() }
                ?.let { songs ->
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
                          .glassCard(androidx.compose.foundation.shape.RoundedCornerShape(32.dp)),
                    )
                  }
                }
            }
            HomeSection.FromTheCommunity -> {
              communityPlaylists
                ?.takeIf { it.isNotEmpty() }
                ?.let { playlists ->
                  item(key = "community_playlists_title") {
                    NavigationTitle(
                      title = stringResource(R.string.from_the_community),
                      modifier = Modifier.animateItem(),
                    )
                  }

                  item(key = "community_playlists_content") {
                    com.aria.music.ui.component.SnapLazyRow(
                      contentPadding = PaddingValues(horizontal = 16.dp),
                      horizontalArrangement = Arrangement.spacedBy(16.dp),
                      modifier = Modifier.animateItem(),
                    ) {
                      items(playlists.distinctBy { it.playlist.id }, key = { it.playlist.id }) {
                        item ->
                        CommunityPlaylistCard(
                          item = item,
                          onClick = { navController.navigateToPlaylistItem(item.playlist) },
                          onSongClick = { song ->
                            playerConnection.playQueue(
                              YouTubeQueue(
                                song.endpoint ?: WatchEndpoint(videoId = song.id),
                                song.toMediaMetadata(),
                              ),
                            )
                          },
                        )
                      }
                    }
                  }
                }
            }
            HomeSection.AccountPlaylists -> {
              accountPlaylists
                ?.takeIf { it.isNotEmpty() }
                ?.let { accountPlaylists ->
                  item(key = "account_playlists_title") {
                    NavigationTitle(
                      label = stringResource(R.string.your_youtube_playlists),
                      title = accountName,
                      thumbnail = {
                        if (url != null) {
                          AsyncImage(
                            model =
                              ImageRequest.Builder(LocalContext.current)
                                .data(url)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .diskCacheKey(url)
                                .crossfade(false)
                                .build(),
                            placeholder = painterResource(id = R.drawable.person),
                            error = painterResource(id = R.drawable.person),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                              Modifier.size(ListThumbnailSize)
                                .clip(RoundedCornerShape(ThumbnailCornerRadius)),
                          )
                        } else {
                          Icon(
                            painter = painterResource(id = R.drawable.person),
                            contentDescription = null,
                            modifier = Modifier.size(ListThumbnailSize),
                          )
                        }
                      },
                      onClick = { navController.navigate("account") },
                      modifier = Modifier.animateItem(),
                    )
                  }

                  item(key = "account_playlists_list") {
                    com.aria.music.ui.component.SnapLazyRow(
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      modifier = Modifier.animateItem(),
                    ) {
                      items(
                        items = accountPlaylists.distinctBy { it.id },
                        key = { it.id },
                      ) { item ->
                        ytGridItem(item)
                      }
                    }
                  }
                }
            }
            HomeSection.ForgottenFavorites -> {
              forgottenFavorites
                ?.takeIf { it.isNotEmpty() }
                ?.let { forgottenFavorites ->
                  item(key = "forgotten_favorites_title") {
                    val forgottenFavoritesTitle = stringResource(R.string.forgotten_favorites)
                    NavigationTitle(
                      title = forgottenFavoritesTitle,
                      modifier = Modifier.animateItem(),
                      onPlayAllClick = {
                        playerConnection.playQueue(
                          ListQueue(
                            title = forgottenFavoritesTitle,
                            items =
                              forgottenFavorites.distinctBy { it.id }.map { it.toMediaItem() },
                          ),
                        )
                      },
                    )
                  }

                  item(key = "forgotten_favorites_list") {
                    val rows = min(4, forgottenFavorites.size)
                    LazyHorizontalGrid(
                      state = forgottenFavoritesLazyGridState,
                      rows = GridCells.Fixed(rows),
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      flingBehavior =
                        rememberSnapFlingBehavior(forgottenFavoritesSnapLayoutInfoProvider),
                      modifier =
                        Modifier.fillMaxWidth().height(ListItemHeight * rows).animateItem(),
                    ) {
                      itemsIndexed(
                        items = forgottenFavorites.distinctBy { it.id },
                        key = { _, it -> it.id },
                      ) { index, originalSong ->
                        val song by
                          database.song(originalSong.id).collectAsState(initial = originalSong)

                        SongListItem(
                          song = song!!,
                          showInLibraryIcon = true,
                          isActive = song!!.id == mediaMetadata?.id,
                          isPlaying = isPlaying,
                          isSwipeable = false,
                          color = Color.Transparent,
                          shape = RoundedCornerShape(12.dp),
                          trailingContent = {
                            IconButton(
                              onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                  SongMenu(
                                    originalSong = song!!,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                  )
                                }
                              },
                            ) {
                              Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                              )
                            }
                          },
                          modifier =
                            Modifier.width(horizontalLazyGridItemWidth)
                              .combinedClickable(
                                onClick = {
                                  if (song!!.id == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                  } else {
                                    playerConnection.playQueue(
                                      YouTubeQueue.radio(song!!.toMediaMetadata()),
                                    )
                                  }
                                },
                                onLongClick = {
                                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                  menuState.show {
                                    SongMenu(
                                      originalSong = song!!,
                                      navController = navController,
                                      onDismiss = menuState::dismiss,
                                    )
                                  }
                                },
                              ),
                        )
                      }
                    }
                  }
                }
            }
            is HomeSection.SimilarRecommendation -> {
              val recommendation = similarRecommendations?.getOrNull(section.index)
              recommendation?.let {
                item(key = "similar_to_title_${section.index}") {
                  NavigationTitle(
                    label = stringResource(R.string.similar_to),
                    title = recommendation.title.title,
                    thumbnail =
                      recommendation.title.thumbnailUrl?.let { thumbnailUrl ->
                        {
                          val shape = RoundedCornerShape(ThumbnailCornerRadius)
                          AsyncImage(
                            model = thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.size(ListThumbnailSize).clip(shape),
                          )
                        }
                      },
                    onClick = {
                      val recTitle = recommendation.title
                      when (recTitle) {
                        is Song -> navController.navigate("album/${recTitle.album!!.id}")
                        is Album -> navController.navigate("album/${recTitle.id}")
                        is Artist -> navController.navigate("artist/${recTitle.id}")
                        is Playlist -> {}
                      }
                    },
                    modifier = Modifier.animateItem(),
                  )
                }

                item(key = "similar_to_list_${section.index}") {
                  com.aria.music.ui.component.SnapLazyRow(
                    contentPadding =
                      WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                    modifier = Modifier.animateItem(),
                  ) {
                    items(recommendation.items.distinctBy { it.id }, key = { it.id }) { item ->
                      ytGridItem(item)
                    }
                  }
                }
              }
            }
            is HomeSection.HomePageSection -> {
              val sectionData = homePage?.sections?.getOrNull(section.index)
              sectionData?.let {
                if (sectionData.isStationListenTogether) return@let
                val rawItems =
                  if (isPodcastPage) {
                    sectionData.items.filter {
                      (it is SongItem && it.isPodcastEpisode) ||
                        (it is PlaylistItem && it.isPodcast)
                    }
                  } else {
                    // Liked Music and "Episodes for later" are not mixes: left out of Home.
                    sectionData.items.filterNot {
                      it is PlaylistItem &&
                        (it.id == "LM" ||
                          it.id == "SE" ||
                          it.title.equals("Liked Music", ignoreCase = true) ||
                          it.title.contains("Episodes for later", ignoreCase = true))
                    }
                  }
                if (rawItems.isEmpty()) return@let

                val sectionSongs = rawItems.filterIsInstance<SongItem>()
                val hasPlayableSongs = sectionSongs.isNotEmpty()

                // A list, as YouTube Music's "Quick picks", only for a section with enough songs to
                // fill it: a single song took a whole row and looked out of place. Fewer songs
                // show as covers, like the other sections.
                val isSongsOnlySection =
                  rawItems.isNotEmpty() &&
                    rawItems.all { it is SongItem } &&
                    sectionSongs.distinctBy { it.id }.size >= HomeSongListMinSongs

                item(key = "home_section_title_${section.index}") {
                  NavigationTitle(
                    title = sectionData.title,
                    label = sectionData.label,
                    // A picture beside the title only for a section about someone ("Similar to",
                    // an artist's picks), named by the line above the title: otherwise it was a
                    // copy of the covers right below it.
                    thumbnail =
                      sectionData.thumbnail
                        ?.takeIf { sectionData.label != null }
                        ?.let { thumbnailUrl ->
                          {
                            val shape = RoundedCornerShape(ThumbnailCornerRadius)
                            AsyncImage(
                              model = thumbnailUrl,
                              contentDescription = null,
                              modifier = Modifier.size(ListThumbnailSize).clip(shape),
                            )
                          }
                        },
                    onClick =
                      sectionData.endpoint?.let { endpoint ->
                        {
                          when {
                            endpoint.browseId == "FEmusic_moods_and_genres" ->
                              navController.navigate("mood_and_genres")
                            endpoint.params != null ->
                              navController.navigate(
                                "youtube_browse/${endpoint.browseId}?params=${endpoint.params}",
                              )
                            else -> navController.navigate("browse/${endpoint.browseId}")
                          }
                        }
                      },
                    onPlayAllClick =
                      if (hasPlayableSongs) {
                        {
                          playerConnection.playQueue(
                            ListQueue(
                              title = sectionData.title,
                              items = sectionSongs.map { it.toMediaMetadata().toMediaItem() },
                            ),
                          )
                        }
                      } else null,
                    modifier = Modifier.animateItem(),
                  )
                }

                if (isSongsOnlySection) {

                  item(key = "home_section_list_${section.index}") {
                    val rowCount = min(4, sectionSongs.size).coerceAtLeast(1)
                    com.aria.music.ui.component.SnapLazyHorizontalGrid(
                      rows = GridCells.Fixed(rowCount),
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(ListItemHeight * rowCount)
                          .padding(bottom = 4.dp)
                          .animateItem(),
                    ) {
                      itemsIndexed(
                        items = sectionSongs.distinctBy { it.id },
                        key = { _, it -> it.id },
                      ) { index, song ->
                        YouTubeListItem(
                          item = song,
                          isActive = song.id == mediaMetadata?.id,
                          isPlaying = isPlaying,
                          isSwipeable = false,
                          // Rows on the background, as on YouTube Music: a filled block with
                          // dividers made the list heavier than the covers around it.
                          color = Color.Transparent,
                          shape = RoundedCornerShape(12.dp),
                          trailingContent = {
                            IconButton(
                              onClick = {
                                menuState.show {
                                  YouTubeSongMenu(
                                    song = song,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                  )
                                }
                              },
                            ) {
                              Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                              )
                            }
                          },
                          modifier =
                            Modifier.width(horizontalLazyGridItemWidth)
                              .combinedClickable(
                                onClick = {
                                  if (song.id == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                  } else {
                                    playerConnection.playQueue(
                                      YouTubeQueue.radio(song.toMediaMetadata()),
                                    )
                                  }
                                },
                                onLongClick = {
                                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                  menuState.show {
                                    YouTubeSongMenu(
                                      song = song,
                                      navController = navController,
                                      onDismiss = menuState::dismiss,
                                    )
                                  }
                                },
                              ),
                        )
                      }
                    }
                  }
                } else {

                  item(key = "home_section_list_${section.index}") {
                    com.aria.music.ui.component.SnapLazyRow(
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      modifier = Modifier.animateItem(),
                    ) {
                      items(rawItems.distinctBy { it.id }, key = { it.id }) { item ->
                        ytGridItem(item)
                      }
                    }
                  }
                }
              }
            }
            is HomeSection.SpotifyRow -> {
              val row = spotifyRows.getOrNull(section.index)
              if (row != null) {
                item(key = "spotify_title_${row.key}") {
                  NavigationTitle(
                    title = row.title,
                    onPlayAllClick =
                      if (row.tracks.isNotEmpty()) {
                        {
                          spotifyViewModel.playTracks(
                            title = row.title,
                            tracks = row.tracks,
                            startIndex = 0,
                            onQueueReady = { playerConnection.playQueue(it) },
                            onError = {
                              scope.launch {
                                snackbarHostState.showSnackbar("Couldn't find this song")
                              }
                            },
                          )
                        }
                      } else null,
                    modifier = Modifier.animateItem(),
                  )
                }
                item(key = "spotify_list_${row.key}") {
                  SpotifyHomeRowContent(
                    row = row,
                    resolvingId = spotifyResolvingId,
                    contentPadding =
                      WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                    onTrackClick = { index ->
                      spotifyViewModel.playTracks(
                        title = row.title,
                        tracks = row.tracks,
                        startIndex = index,
                        onQueueReady = { playerConnection.playQueue(it) },
                        onError = {
                          scope.launch {
                            val r =
                              snackbarHostState.showSnackbar(
                                "Couldn't find a playable version of this song",
                                actionLabel = "Try again",
                              )
                            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                              spotifyViewModel.playTracks(
                                title = row.title,
                                tracks = row.tracks,
                                startIndex = index,
                                onQueueReady = { playerConnection.playQueue(it) },
                                onError = {},
                              )
                            }
                          }
                        },
                      )
                    },
                    onTileClick = { tile ->
                      val notFound: () -> Unit = {
                        scope.launch {
                          snackbarHostState.showSnackbar("Couldn't find this on YouTube Music")
                        }
                      }
                      when (tile) {
                        is SpotifyHomeTile.Playlist ->
                          navController.navigate(
                            "spotify_playlist/${tile.id}?title=${Uri.encode(tile.title)}" +
                              "&cover=${Uri.encode(tile.imageUrl.orEmpty())}",
                          )
                        is SpotifyHomeTile.Album ->
                          spotifyViewModel.openAlbum(
                            tile.title,
                            tile.artistName,
                            onFound = { navController.navigate("album/$it") },
                            onError = notFound,
                          )
                        is SpotifyHomeTile.Artist ->
                          spotifyViewModel.openArtist(
                            tile.title,
                            onFound = { navController.navigate("artist/$it") },
                            onError = notFound,
                          )
                        is SpotifyHomeTile.Track -> Unit
                      }
                    },
                    modifier = Modifier.animateItem(),
                  )
                }
              }
            }
            HomeSection.SpotifyConnect -> {
              item(key = "spotify_connect") {
                SpotifyConnectCard(
                  onConnect = { navController.navigate("settings/spotify_login") },
                  modifier = Modifier.animateItem(),
                )
              }
            }
            HomeSection.MoodAndGenres -> {
              explorePage?.moodAndGenres?.let { moodAndGenres ->
                item(key = "mood_and_genres_title") {
                  NavigationTitle(
                    title = stringResource(R.string.mood_and_genres),
                    onClick = { navController.navigate("mood_and_genres") },
                    modifier = Modifier.animateItem(),
                  )
                }
                item(key = "mood_and_genres_list") {
                  com.aria.music.ui.component.SnapLazyHorizontalGrid(
                    rows = GridCells.Fixed(2),
                    contentPadding = PaddingValues(6.dp),
                    modifier =
                      Modifier.height((MoodAndGenresButtonHeight + 12.dp) * 2 + 12.dp)
                        .animateItem(),
                  ) {
                    items(moodAndGenres.distinctBy { it.title }, key = { it.title }) {
                      MoodAndGenresButton(
                        title = it.title,
                        onClick = {
                          navController.navigate(
                            "youtube_browse/${it.endpoint.browseId}?params=${it.endpoint.params}",
                          )
                        },
                        modifier = Modifier.padding(6.dp).width(180.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        if (
          isLoading ||
            !(spotifyActive && selectedChip == null) &&
              homePage?.continuation != null &&
              homePage?.sections?.isNotEmpty() == true
        ) {
          item(key = "loading_shimmer") {
            ShimmerHost(modifier = Modifier.animateItem()) {
              // 1. Quick Picks Skeleton
              Row(
                modifier =
                  Modifier.horizontalScroll(rememberScrollState())
                    .padding(
                      WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                    ),
              ) {
                repeat(3) {
                  Spacer(
                    modifier =
                      Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        .width(300.dp)
                        .height(360.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                  )
                }
              }

              // 2. Speed Dial Skeleton
              TextPlaceholder(
                height = 36.dp,
                modifier = Modifier.padding(12.dp).width(200.dp),
              )
              Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                repeat(2) {
                  Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(3) {
                      GridItemPlaceHolder(modifier = Modifier.weight(1f), fillMaxWidth = true)
                    }
                  }
                }
              }

              // 3. Generic Row Skeleton
              TextPlaceholder(
                height = 36.dp,
                modifier = Modifier.padding(12.dp).width(250.dp),
              )
              Row(
                modifier =
                  Modifier.horizontalScroll(rememberScrollState())
                    .padding(
                      WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                    ),
              ) {
                repeat(4) { GridItemPlaceHolder() }
              }
            }
          }
        }

        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(30.dp)) }
      }
    }
  }
}
