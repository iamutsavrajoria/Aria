package com.aria.music.ui.screens.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.constants.AlbumViewTypeKey
import com.aria.music.constants.CONTENT_TYPE_HEADER
import com.aria.music.constants.CONTENT_TYPE_PLAYLIST
import com.aria.music.constants.GridItemSize
import com.aria.music.constants.GridItemsSizeKey
import com.aria.music.constants.GridThumbnailHeight
import com.aria.music.constants.LibraryViewType
import com.aria.music.constants.MixSortDescendingKey
import com.aria.music.constants.MixSortType
import com.aria.music.constants.MixSortTypeKey
import com.aria.music.constants.ShowBottomPlaylistKey
import com.aria.music.constants.ShowCachedPlaylistKey
import com.aria.music.constants.ShowDownloadedPlaylistKey
import com.aria.music.constants.ShowExportedPlaylistKey
import com.aria.music.constants.ShowLikedPlaylistKey
import com.aria.music.constants.ShowTopPlaylistKey
import com.aria.music.constants.YtmSyncKey
import com.aria.music.db.entities.Album
import com.aria.music.db.entities.Artist
import com.aria.music.db.entities.Playlist
import com.aria.music.db.entities.PlaylistEntity
import com.aria.music.extensions.reversed
import com.aria.music.ui.component.AlbumGridItem
import com.aria.music.ui.component.AlbumListItem
import com.aria.music.ui.component.ArtistGridItem
import com.aria.music.ui.component.ArtistListItem
import com.aria.music.ui.component.AutoPlaylistButton
import com.aria.music.ui.component.LibraryPlaylistGridItem
import com.aria.music.ui.component.LibraryPlaylistListItem
import com.aria.music.ui.component.LocalMenuState
import com.aria.music.ui.component.SortHeader
import com.aria.music.ui.menu.AlbumMenu
import com.aria.music.ui.menu.ArtistMenu
import com.aria.music.utils.rememberEnumPreference
import com.aria.music.utils.rememberPreference
import com.aria.music.viewmodels.LibraryMixViewModel
import java.text.Collator
import java.time.LocalDateTime
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class LibrarySource { ARIA, YOUTUBE }

@OptIn(
  ExperimentalFoundationApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun LibraryMixScreen(
  navController: NavController,
  filterContent: @Composable () -> Unit,
  source: LibrarySource = LibrarySource.ARIA,
  viewModel: LibraryMixViewModel = hiltViewModel(),
) {
  val menuState = LocalMenuState.current
  val haptic = LocalHapticFeedback.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

  var viewType by rememberEnumPreference(AlbumViewTypeKey, LibraryViewType.GRID)
  val (sortType, onSortTypeChange) = rememberEnumPreference(MixSortTypeKey, MixSortType.CREATE_DATE)
  val (sortDescending, onSortDescendingChange) = rememberPreference(MixSortDescendingKey, true)
  val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)

  val (ytmSync) = rememberPreference(YtmSyncKey, true)

  val foldersVm: com.aria.music.viewmodels.LibraryFoldersViewModel = hiltViewModel()
  val allFolders by foldersVm.folders.collectAsState()
  val folderSources by foldersVm.folderSources.collectAsState()
  val folderCounts by foldersVm.counts.collectAsState()
  val hiddenIds by foldersVm.hiddenIds.collectAsState()
  val tabFolderSource =
    if (source == LibrarySource.ARIA) com.aria.music.viewmodels.FolderSource.ARIA
    else com.aria.music.viewmodels.FolderSource.YOUTUBE
  val tabFolders =
    allFolders.filter {
      (folderSources[it.id] ?: com.aria.music.viewmodels.FolderSource.ARIA) == tabFolderSource
    }
  var selectionMode by remember { mutableStateOf(false) }
  val selectedIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }
  var folderToRename by remember {
    mutableStateOf<com.aria.music.db.entities.PlaylistFolderEntity?>(null)
  }
  var folderToDelete by remember {
    mutableStateOf<com.aria.music.db.entities.PlaylistFolderEntity?>(null)
  }
  fun exitSelection() {
    selectionMode = false
    selectedIds.clear()
  }
  fun toggleSelected(id: String) {
    if (id in selectedIds) selectedIds.remove(id) else selectedIds.add(id)
  }
  androidx.activity.compose.BackHandler(enabled = selectionMode) { exitSelection() }

  val topSize by viewModel.topValue.collectAsState(initial = 50)
  val likedPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(id = UUID.randomUUID().toString(), name = stringResource(R.string.liked)),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val downloadPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(id = UUID.randomUUID().toString(), name = stringResource(R.string.offline)),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val topPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(
          id = UUID.randomUUID().toString(),
          name = stringResource(R.string.my_top) + " $topSize",
        ),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val cachePlaylist =
    Playlist(
      playlist =
        PlaylistEntity(
          id = UUID.randomUUID().toString(),
          name = stringResource(R.string.cached_playlist),
        ),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val uploadedPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(
          id = UUID.randomUUID().toString(),
          name = stringResource(R.string.uploaded_playlist),
        ),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val (showLikedPref) = rememberPreference(ShowLikedPlaylistKey, true)
  val showLiked = showLikedPref && source == LibrarySource.ARIA
  val (showDownloadedPref) = rememberPreference(ShowDownloadedPlaylistKey, true)
  val showDownloaded = showDownloadedPref && source == LibrarySource.ARIA
  val (showExportedPref) = rememberPreference(ShowExportedPlaylistKey, true)
  val showExported = false
  val (showTopPref) = rememberPreference(ShowTopPlaylistKey, true)
  val showTop = showTopPref && source == LibrarySource.ARIA
  val (showBottomPref) = rememberPreference(ShowBottomPlaylistKey, true)
  val showBottom = false
  val (showCachedPref) = rememberPreference(ShowCachedPlaylistKey, true)
  val showCached = false

  val albums = viewModel.albums.collectAsState()
  val artist = viewModel.artists.collectAsState()
  val playlist = viewModel.playlists.collectAsState()

  val collator = Collator.getInstance(Locale.getDefault())
  collator.strength = Collator.PRIMARY

  fun <T> List<T>.sortItems(): List<T> {
    return when (sortType) {
      MixSortType.CREATE_DATE ->
        this.sortedBy { item ->
          when (item) {
            is Album -> item.album.bookmarkedAt
            is Artist -> item.artist.bookmarkedAt
            is Playlist -> item.playlist.createdAt
            else -> LocalDateTime.now()
          }
        }
      MixSortType.NAME ->
        this.sortedWith(
          compareBy(collator) { item ->
            when (item) {
              is Album -> item.album.title
              is Artist -> item.artist.name
              is Playlist -> item.playlist.name
              else -> ""
            }
          },
        )
      MixSortType.LAST_UPDATED ->
        this.sortedBy { item ->
          when (item) {
            is Album -> item.album.lastUpdateTime
            is Artist -> item.artist.lastUpdateTime
            is Playlist -> item.playlist.lastUpdateTime
            else -> LocalDateTime.now()
          }
        }
    }.reversed(sortDescending)
  }

  // Aria: playlists made in Aria. YouTube: playlists synced from your YouTube Music account,
  // plus its saved albums and followed artists.
  val sourcePlaylists =
    playlist.value.filter {
      if (source == LibrarySource.ARIA) it.playlist.browseId == null
      else it.playlist.browseId != null
    }
  val sortedPlaylists = sourcePlaylists.sortItems()
  val pinnedPlaylists = sortedPlaylists.filter { it.playlist.isPinned }
  val otherPlaylists = sortedPlaylists.filterNot { it.playlist.isPinned }
  val allPlaylists =
    (pinnedPlaylists + otherPlaylists).distinctBy { it.id }.filter { it.id !in hiddenIds }
  val sortedArtists = if (source == LibrarySource.YOUTUBE) artist.value.sortItems() else emptyList()
  val sortedAlbums = if (source == LibrarySource.YOUTUBE) albums.value.sortItems() else emptyList()

  val coroutineScope = rememberCoroutineScope()

  val lazyListState = rememberLazyListState()
  val lazyGridState = rememberLazyGridState()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      when (viewType) {
        LibraryViewType.LIST -> lazyListState.animateScrollToItem(0)
        LibraryViewType.GRID -> lazyGridState.animateScrollToItem(0)
      }
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }

  LaunchedEffect(Unit) {
    if (ytmSync) {
      withContext(Dispatchers.IO) { viewModel.syncAllLibrary() }
    }
  }

  val isRefreshing by viewModel.isRefreshing.collectAsState()
  val pullRefreshState = rememberPullToRefreshState()

  val headerContent =
    @Composable {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 2.dp),
      ) {
        SortHeader(
          sortType = sortType,
          sortDescending = sortDescending,
          onSortTypeChange = onSortTypeChange,
          onSortDescendingChange = onSortDescendingChange,
          sortTypeText = { type ->
            when (type) {
              MixSortType.CREATE_DATE -> R.string.sort_by_create_date
              MixSortType.LAST_UPDATED -> R.string.sort_by_last_updated
              MixSortType.NAME -> R.string.sort_by_name
            }
          },
        )
      }
    }

  PullToRefreshBox(
    state = pullRefreshState,
    isRefreshing = isRefreshing,
    onRefresh = viewModel::refresh,
    modifier = Modifier.fillMaxSize(),
    indicator = {
      com.aria.music.ui.component.AriaLoadingIndicator(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        modifier = Modifier.align(Alignment.TopCenter),
      )
    },
  ) {
    when (viewType) {
      LibraryViewType.LIST ->
        LazyColumn(
          state = lazyListState,
          contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
          modifier = Modifier.fillMaxSize(),
        ) {
          item(
            key = "filter",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            filterContent()
          }

          item(
            key = "auto_playlists_grid",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            FlowRow(
              maxItemsInEachRow = 2,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            ) {
              val itemModifier = Modifier.weight(1f)
              if (showLiked) {
                AutoPlaylistButton(
                  title = stringResource(R.string.liked),
                  icon = R.drawable.favorite,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("auto_playlist/liked") },
                  modifier = itemModifier,
                )
              }
              if (showDownloaded) {
                AutoPlaylistButton(
                  title = stringResource(R.string.offline),
                  icon = R.drawable.offline,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("auto_playlist/downloaded") },
                  modifier = itemModifier,
                )
              }
              if (showExported) {
                AutoPlaylistButton(
                  title = stringResource(R.string.action_exported),
                  icon = R.drawable.download,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("auto_playlist/exported") },
                  modifier = itemModifier,
                )
              }
              if (showCached) {
                AutoPlaylistButton(
                  title = stringResource(R.string.cached_playlist),
                  icon = R.drawable.cached,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("cache_playlist/cached") },
                  modifier = itemModifier,
                )
              }

              if (showTop) {
                AutoPlaylistButton(
                  title = stringResource(R.string.my_top) + " $topSize",
                  icon = R.drawable.trending_up,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("top_playlist/$topSize") },
                  modifier = itemModifier,
                )
              }
              if (showBottom) {
                AutoPlaylistButton(
                  title = stringResource(R.string.my_bottom) + " 50",
                  icon = R.drawable.trending_down,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("bottom_playlist/50") },
                  modifier = itemModifier,
                )
              }
              AutoPlaylistButton(
                title = stringResource(R.string.filter_local),
                icon = R.drawable.snippet_folder,
                iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                onClick = { navController.navigate("local_songs") },
                modifier = itemModifier,
              )
              AutoPlaylistButton(
                title = "Taste Mix",
                icon = R.drawable.playlist_play,
                iconTint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                onClick = { navController.navigate("generate") },
                modifier = itemModifier,
              )
            }
          }

          val totalPlaylists = allPlaylists.size
          item(
            key = "playlists_header",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.filter_playlists),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (totalPlaylists > 0) {
                  Text(
                    text = pluralStringResource(R.plurals.n_playlist, totalPlaylists, totalPlaylists),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
                androidx.compose.material3.IconButton(
                  onClick = { if (selectionMode) exitSelection() else selectionMode = true },
                ) {
                  androidx.compose.material3.Icon(
                    painter =
                      androidx.compose.ui.res.painterResource(
                        if (selectionMode) R.drawable.close else R.drawable.select_all,
                      ),
                    contentDescription = "Select playlists",
                  )
                }
              }
            }
          }

          item(
            key = "header",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            headerContent()
          }

          if (!selectionMode) {
            items(items = tabFolders, key = { "folder_" + it.id }) { folder ->
              com.aria.music.ui.component.FolderListItem(
                folder = folder,
                playlistCount = folderCounts[folder.id] ?: 0,
                onClick = { navController.navigate("playlist_folder/${folder.id}") },
                onRename = { folderToRename = folder },
                onDelete = { folderToDelete = folder },
                modifier = Modifier.animateItem(),
              )
            }
          }

          if (allPlaylists.isEmpty()) {
            item(
              key = "playlists_empty",
              contentType = CONTENT_TYPE_HEADER,
            ) {
              Text(
                text = stringResource(R.string.library_playlist_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
          } else {
            items(
              items = allPlaylists,
              key = { "playlist_${it.id}" },
              contentType = { CONTENT_TYPE_PLAYLIST },
            ) { playlist ->
              if (selectionMode) {
                com.aria.music.ui.component.SelectablePlaylistListItem(
                  playlist = playlist,
                  selected = playlist.id in selectedIds,
                  onClick = { toggleSelected(playlist.id) },
                  modifier = Modifier.animateItem(),
                )
              } else {
                LibraryPlaylistListItem(
                  navController = navController,
                  menuState = menuState,
                  coroutineScope = coroutineScope,
                  playlist = playlist,
                  modifier = Modifier.animateItem(),
                )
              }
            }
          }

          if (sortedArtists.isNotEmpty()) {
            item(
              key = "artists_header",
              contentType = CONTENT_TYPE_HEADER,
            ) {
              androidx.compose.material3.Text(
                text = stringResource(R.string.filter_artists),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
              )
            }

            items(
              items = sortedArtists.distinctBy { it.id },
              key = { "artist_${it.id}" },
              contentType = { "artist" },
            ) { item ->
              ArtistListItem(
                artist = item,
                trailingContent = {
                  IconButton(
                    onClick = {
                      menuState.show {
                        ArtistMenu(
                          originalArtist = item,
                          coroutineScope = coroutineScope,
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
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = { navController.navigate("artist/${item.id}") },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          ArtistMenu(
                            originalArtist = item,
                            coroutineScope = coroutineScope,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }

          if (sortedAlbums.isNotEmpty()) {
            item(
              key = "albums_header",
              contentType = CONTENT_TYPE_HEADER,
            ) {
              androidx.compose.material3.Text(
                text = stringResource(R.string.filter_albums),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
              )
            }

            items(
              items = sortedAlbums.distinctBy { it.id },
              key = { "album_${it.id}" },
              contentType = { "album" },
            ) { item ->
              AlbumListItem(
                album = item,
                isActive = item.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                trailingContent = {
                  IconButton(
                    onClick = {
                      menuState.show {
                        AlbumMenu(
                          originalAlbum = item,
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
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = { navController.navigate("album/${item.id}") },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          AlbumMenu(
                            originalAlbum = item,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }
        }
      LibraryViewType.GRID ->
        LazyVerticalGrid(
          state = lazyGridState,
          columns =
            GridCells.Adaptive(
              minSize =
                GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp,
            ),
          contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
          modifier = Modifier.fillMaxSize(),
        ) {
          item(
            key = "filter",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            filterContent()
          }

          item(
            key = "auto_playlists_grid",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            FlowRow(
              maxItemsInEachRow = 2,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            ) {
              val itemModifier = Modifier.weight(1f)
              if (showLiked) {
                AutoPlaylistButton(
                  title = stringResource(R.string.liked),
                  icon = R.drawable.favorite,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("auto_playlist/liked") },
                  modifier = itemModifier,
                )
              }
              if (showDownloaded) {
                AutoPlaylistButton(
                  title = stringResource(R.string.offline),
                  icon = R.drawable.offline,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("auto_playlist/downloaded") },
                  modifier = itemModifier,
                )
              }
              if (showExported) {
                AutoPlaylistButton(
                  title = stringResource(R.string.action_exported),
                  icon = R.drawable.download,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("auto_playlist/exported") },
                  modifier = itemModifier,
                )
              }
              if (showCached) {
                AutoPlaylistButton(
                  title = stringResource(R.string.cached_playlist),
                  icon = R.drawable.cached,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("cache_playlist/cached") },
                  modifier = itemModifier,
                )
              }

              if (showTop) {
                AutoPlaylistButton(
                  title = stringResource(R.string.my_top) + " $topSize",
                  icon = R.drawable.trending_up,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("top_playlist/$topSize") },
                  modifier = itemModifier,
                )
              }
              if (showBottom) {
                AutoPlaylistButton(
                  title = stringResource(R.string.my_bottom) + " 50",
                  icon = R.drawable.trending_down,
                  iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                  onClick = { navController.navigate("bottom_playlist/50") },
                  modifier = itemModifier,
                )
              }
              AutoPlaylistButton(
                title = stringResource(R.string.filter_local),
                icon = R.drawable.snippet_folder,
                iconTint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                onClick = { navController.navigate("local_songs") },
                modifier = itemModifier,
              )
              AutoPlaylistButton(
                title = "Taste Mix",
                icon = R.drawable.playlist_play,
                iconTint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                onClick = { navController.navigate("generate") },
                modifier = itemModifier,
              )
            }
          }

          val totalPlaylists = allPlaylists.size
          item(
            key = "playlists_header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.filter_playlists),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (totalPlaylists > 0) {
                  Text(
                    text = pluralStringResource(R.plurals.n_playlist, totalPlaylists, totalPlaylists),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
                androidx.compose.material3.IconButton(
                  onClick = { if (selectionMode) exitSelection() else selectionMode = true },
                ) {
                  androidx.compose.material3.Icon(
                    painter =
                      androidx.compose.ui.res.painterResource(
                        if (selectionMode) R.drawable.close else R.drawable.select_all,
                      ),
                    contentDescription = "Select playlists",
                  )
                }
              }
            }
          }

          item(
            key = "header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            headerContent()
          }

          if (!selectionMode) {
            items(items = tabFolders, key = { "folder_" + it.id }) { folder ->
              com.aria.music.ui.component.FolderGridItem(
                folder = folder,
                playlistCount = folderCounts[folder.id] ?: 0,
                onClick = { navController.navigate("playlist_folder/${folder.id}") },
                onRename = { folderToRename = folder },
                onDelete = { folderToDelete = folder },
                modifier = Modifier.animateItem(),
              )
            }
          }

          if (allPlaylists.isEmpty()) {
            item(
              key = "playlists_empty",
              span = { GridItemSpan(maxLineSpan) },
              contentType = CONTENT_TYPE_HEADER,
            ) {
              Text(
                text = stringResource(R.string.library_playlist_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
          } else {
            items(
              items = allPlaylists,
              key = { "playlist_${it.id}" },
              contentType = { CONTENT_TYPE_PLAYLIST },
            ) { playlist ->
              if (selectionMode) {
                com.aria.music.ui.component.SelectablePlaylistGridItem(
                  playlist = playlist,
                  selected = playlist.id in selectedIds,
                  onClick = { toggleSelected(playlist.id) },
                  modifier = Modifier.animateItem(),
                )
              } else {
                LibraryPlaylistGridItem(
                  navController = navController,
                  menuState = menuState,
                  coroutineScope = coroutineScope,
                  playlist = playlist,
                  modifier = Modifier.animateItem(),
                )
              }
            }
          }

          if (sortedArtists.isNotEmpty()) {
            item(
              key = "artists_header",
              span = { GridItemSpan(maxLineSpan) },
              contentType = CONTENT_TYPE_HEADER,
            ) {
              androidx.compose.material3.Text(
                text = stringResource(R.string.filter_artists),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
              )
            }

            items(
              items = sortedArtists.distinctBy { it.id },
              key = { "artist_${it.id}" },
              contentType = { "artist" },
            ) { item ->
              ArtistGridItem(
                artist = item,
                fillMaxWidth = true,
                modifier =
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = { navController.navigate("artist/${item.id}") },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          ArtistMenu(
                            originalArtist = item,
                            coroutineScope = coroutineScope,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }

          if (sortedAlbums.isNotEmpty()) {
            item(
              key = "albums_header",
              span = { GridItemSpan(maxLineSpan) },
              contentType = CONTENT_TYPE_HEADER,
            ) {
              androidx.compose.material3.Text(
                text = stringResource(R.string.filter_albums),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
              )
            }

            items(
              items = sortedAlbums.distinctBy { it.id },
              key = { "album_${it.id}" },
              contentType = { "album" },
            ) { item ->
              AlbumGridItem(
                album = item,
                isActive = item.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                coroutineScope = coroutineScope,
                fillMaxWidth = true,
                modifier =
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = { navController.navigate("album/${item.id}") },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          AlbumMenu(
                            originalAlbum = item,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }
        }
    }
    if (selectionMode) {
      com.aria.music.ui.component.PlaylistSelectionBar(
        selectedCount = selectedIds.size,
        onSelectAll = {
          val all = allPlaylists.map { it.id }
          if (selectedIds.containsAll(all)) selectedIds.clear()
          else {
            selectedIds.clear()
            selectedIds.addAll(all)
          }
        },
        onClose = { exitSelection() },
        actions =
          listOf(
            com.aria.music.ui.component.SelectionAction(R.drawable.folder, "Make folder") {
              foldersVm.createFolder("New folder", selectedIds.toList())
              exitSelection()
            },
          ),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(
              LocalPlayerAwareWindowInsets.current.only(
                androidx.compose.foundation.layout.WindowInsetsSides.Bottom,
              ),
            ),
      )
    }
  }
  folderToRename?.let { folder ->
    com.aria.music.ui.component.FolderNameDialog(
      title = "Rename folder",
      initialName = folder.name,
      onDismiss = { folderToRename = null },
      onDone = { name ->
        foldersVm.renameFolder(folder.id, name)
        folderToRename = null
      },
    )
  }
  folderToDelete?.let { folder ->
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { folderToDelete = null },
      title = { androidx.compose.material3.Text("Delete \"${folder.name}\"?") },
      text = {
        androidx.compose.material3.Text(
          "Only the folder is removed. The playlists inside it go back to your library.",
        )
      },
      confirmButton = {
        androidx.compose.material3.TextButton(
          onClick = {
            foldersVm.deleteFolder(folder.id)
            folderToDelete = null
          },
        ) {
          androidx.compose.material3.Text(stringResource(R.string.delete))
        }
      },
      dismissButton = {
        androidx.compose.material3.TextButton(onClick = { folderToDelete = null }) {
          androidx.compose.material3.Text(stringResource(android.R.string.cancel))
        }
      },
    )
  }
}
