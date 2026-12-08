package com.aria.music.ui.screens.library

import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.R
import com.aria.music.constants.CONTENT_TYPE_HEADER
import com.aria.music.constants.GridItemSize
import com.aria.music.constants.GridItemsSizeKey
import com.aria.music.constants.GridThumbnailHeight
import com.aria.music.constants.ThumbnailCornerRadius
import com.aria.music.extensions.reversed
import com.aria.music.spotify.SpotifyMapper
import com.aria.music.ui.component.GridItem
import com.aria.music.ui.component.SortHeader
import com.aria.music.ui.component.shimmer.ListItemPlaceHolder
import com.aria.music.ui.component.shimmer.ShimmerHost
import com.aria.music.utils.rememberEnumPreference
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.launch

internal const val SPOTIFY_LIKED_SONGS_COVER =
  "https://misc.scdn.co/liked-songs/liked-songs-640.png"

private enum class SpotifyPlaylistSortType {
  DEFAULT,
  NAME,
  SONG_COUNT,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibrarySpotifyScreen(
  navController: NavController,
  filterContent: @Composable () -> Unit,
  viewModel: LibrarySpotifyViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsState()
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val lifecycleOwner = LocalLifecycleOwner.current
  val lazyGridState = rememberLazyGridState()
  val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
  val viewType by rememberEnumPreference(com.aria.music.constants.AlbumViewTypeKey, com.aria.music.constants.LibraryViewType.GRID)
  val isList = viewType == com.aria.music.constants.LibraryViewType.LIST
  var spotifySortType by rememberSaveable { mutableStateOf(SpotifyPlaylistSortType.DEFAULT) }
  var spotifySortDescending by rememberSaveable { mutableStateOf(false) }
  val collator = remember {
    Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
  }
  val foldersVm: com.aria.music.viewmodels.LibraryFoldersViewModel = hiltViewModel()
  val allFolders by foldersVm.folders.collectAsState()
  val folderSources by foldersVm.folderSources.collectAsState()
  val folderCounts by foldersVm.counts.collectAsState()
  val hiddenIds by foldersVm.hiddenIds.collectAsState()
  val spotifyFolders =
    allFolders.filter { folderSources[it.id] == com.aria.music.viewmodels.FolderSource.SPOTIFY }
  var selectionMode by remember { mutableStateOf(false) }
  val selectedIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }
  var folderToDelete by remember {
    mutableStateOf<com.aria.music.db.entities.PlaylistFolderEntity?>(null)
  }
  fun exitSelection() {
    selectionMode = false
    selectedIds.clear()
  }
  androidx.activity.compose.BackHandler(enabled = selectionMode) { exitSelection() }
  val sortedPlaylists =
    remember(uiState.playlists, spotifySortType, spotifySortDescending, collator, hiddenIds) {
      val base =
        when (spotifySortType) {
          SpotifyPlaylistSortType.DEFAULT -> uiState.playlists
          SpotifyPlaylistSortType.NAME ->
            uiState.playlists.sortedWith(compareBy(collator) { it.name })
          SpotifyPlaylistSortType.SONG_COUNT -> uiState.playlists.sortedBy { it.tracks?.total ?: 0 }
        }
      base.reversed(spotifySortDescending).filter { "spotify:" + it.id !in hiddenIds }
    }
  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      lazyGridState.animateScrollToItem(0)
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyVerticalGrid(
      state = lazyGridState,
      columns =
        if (isList) GridCells.Fixed(1)
        else
          GridCells.Adaptive(
            minSize = GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp,
          ),
      modifier = Modifier.fillMaxSize(),
      contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
    ) {
      item(
        key = "filter",
        span = { GridItemSpan(maxLineSpan) },
        contentType = CONTENT_TYPE_HEADER,
      ) {
        filterContent()
      }

      if (!uiState.isAuthenticated) {
        item(
          key = "playlists_heading",
          span = { GridItemSpan(maxLineSpan) },
          contentType = CONTENT_TYPE_HEADER,
        ) {
          Text(
            text = stringResource(R.string.playlists),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
              Modifier.fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
          )
        }

        item(
          key = "spotify_playlists_heading",
          span = { GridItemSpan(maxLineSpan) },
          contentType = CONTENT_TYPE_HEADER,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_spotify),
              contentDescription = null,
              tint = Color(0xFF1DB954),
              modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = stringResource(R.string.spotify_playlists_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        item(
          key = "spotify_connect_banner",
          span = { GridItemSpan(maxLineSpan) },
        ) {
          SpotifyConnectBanner(
            isRefreshing = uiState.isLoading,
            onConnect = {
              navController.navigate("settings/spotify_import")
            },
            onRefresh = {
              coroutineScope.launch {
                val success = viewModel.refreshAndAwait()
                Toast.makeText(
                    context,
                    context.getString(
                      if (success) R.string.spotify_sync_success else R.string.spotify_sync_failed,
                    ),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            },
            modifier = Modifier.padding(horizontal = 16.dp),
          )
        }
      } else if (uiState.isLoading && uiState.playlists.isEmpty()) {
        item(
          key = "loading",
          span = { GridItemSpan(maxLineSpan) },
        ) {
          ShimmerHost(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            repeat(5) { ListItemPlaceHolder() }
          }
        }
      } else {
        // Authenticated Spotify Profile Header
        item(
          key = "profile_header",
          span = { GridItemSpan(maxLineSpan) },
          contentType = CONTENT_TYPE_HEADER,
        ) {
          SpotifyProfileHeader(
            accountName = uiState.accountName ?: "Spotify User",
            avatarUrl = uiState.avatarUrl,
            isRefreshing = uiState.isLoading,
            onRefresh = {
              coroutineScope.launch {
                val success = viewModel.refreshAndAwait()
                Toast.makeText(
                    context,
                    context.getString(
                      if (success) R.string.spotify_sync_success else R.string.spotify_sync_failed,
                    ),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
          )
        }

        // Header: Your Playlists
        item(
          key = "playlists_header",
          span = { GridItemSpan(maxLineSpan) },
          contentType = CONTENT_TYPE_HEADER,
        ) {
          val totalPlaylists = uiState.playlists.size + 1
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.spotify_playlists_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = pluralStringResource(R.plurals.n_playlist, totalPlaylists, totalPlaylists),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }

        item(
          key = "playlists_sort",
          span = { GridItemSpan(maxLineSpan) },
          contentType = CONTENT_TYPE_HEADER,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 2.dp),
          ) {
            SortHeader(
              sortType = spotifySortType,
              sortDescending = spotifySortDescending,
              onSortTypeChange = { spotifySortType = it },
              onSortDescendingChange = { spotifySortDescending = it },
              sortTypeText = { sortType ->
                when (sortType) {
                  SpotifyPlaylistSortType.DEFAULT -> R.string.default_
                  SpotifyPlaylistSortType.NAME -> R.string.sort_by_name
                  SpotifyPlaylistSortType.SONG_COUNT -> R.string.sort_by_song_count
                }
              },
            )
            Spacer(Modifier.weight(1f))
            androidx.compose.material3.IconButton(
              onClick = { if (selectionMode) exitSelection() else selectionMode = true },
            ) {
              Icon(
                painter = painterResource(if (selectionMode) R.drawable.close else R.drawable.select_all),
                contentDescription = "Select playlists",
              )
            }
          }
        }

        // Liked Songs Pinned Grid Item
        item(key = "liked_songs") {
          val songCount = uiState.likedSongsCount ?: 0
          LibItem(
              isList = isList,
            title = {
              Text(
                text = stringResource(R.string.spotify_liked_songs),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            subtitle = {
              Text(
                text = pluralStringResource(R.plurals.n_song, songCount, songCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            badges = {
              Icon(
                painter = painterResource(R.drawable.ic_push_pin),
                contentDescription = null,
                tint = Color(0xFF1DB954),
                modifier = Modifier.size(14.dp).padding(end = 2.dp),
              )
            },
            thumbnailContent = {
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(ThumbnailCornerRadius))
                    .background(
                      Brush.linearGradient(
                        listOf(
                          Color(0xFF450AF5),
                          Color(0xFF8E8EE5),
                          Color(0xFFABEDD8),
                        ),
                      ),
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  painter = painterResource(R.drawable.favorite),
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(32.dp),
                )
                AsyncImage(
                  model = SPOTIFY_LIKED_SONGS_COVER,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            },
            fillMaxWidth = true,
            modifier =
              Modifier.fillMaxWidth().clickable {
                val titleEnc = Uri.encode("Liked Songs")
                val coverEnc = Uri.encode(SPOTIFY_LIKED_SONGS_COVER)
                navController.navigate("spotify_playlist/liked?title=$titleEnc&cover=$coverEnc")
              },
          )
        }

        if (!selectionMode && spotifyFolders.isNotEmpty()) {
          items(items = spotifyFolders, key = { "afolder_" + it.id }) { folder ->
            LibItem(
              isList = isList,
              title = {
                Text(
                  text = folder.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              subtitle = {
                val n = folderCounts[folder.id] ?: 0
                Text(
                  text = if (n == 1) "1 playlist" else "$n playlists",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              thumbnailContent = {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.fillMaxSize()
                      .clip(RoundedCornerShape(ThumbnailCornerRadius))
                      .background(MaterialTheme.colorScheme.secondaryContainer),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.folder),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(32.dp),
                  )
                }
              },
              fillMaxWidth = true,
              modifier =
                Modifier.fillMaxWidth()
                  .combinedClickable(
                    onClick = { navController.navigate("playlist_folder/${folder.id}") },
                    onLongClick = { folderToDelete = folder },
                  ),
            )
          }
        }

        if (sortedPlaylists.isNotEmpty()) {
          items(
            items = sortedPlaylists,
            key = { it.id },
          ) { playlist ->
            val coverUrl = SpotifyMapper.getPlaylistThumbnail(playlist)
            val countText = playlist.tracks?.total?.let { "$it songs" } ?: ""

            LibItem(
              isList = isList,
              title = {
                Text(
                  text = playlist.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              subtitle = {
                if (countText.isNotBlank()) {
                  Text(
                    text = countText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              },
              thumbnailContent = {
                AsyncImage(
                  model = coverUrl,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.fillMaxSize()
                      .clip(RoundedCornerShape(ThumbnailCornerRadius))
                      .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
              },
              badges = {
                if ("spotify:" + playlist.id in selectedIds) {
                  Icon(
                    painter = painterResource(R.drawable.check),
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                }
              },
              fillMaxWidth = true,
              modifier =
                Modifier.fillMaxWidth().clickable {
                  val key = "spotify:" + playlist.id
                  if (selectionMode) {
                    if (key in selectedIds) selectedIds.remove(key) else selectedIds.add(key)
                  } else {
                    val titleEnc = Uri.encode(playlist.name)
                    val coverEnc = Uri.encode(coverUrl.orEmpty())
                    navController.navigate(
                      "spotify_playlist/${playlist.id}?title=$titleEnc&cover=$coverEnc",
                    )
                  }
                },
            )
          }
        }

        if (uiState.folders.isNotEmpty()) {
          item(
            key = "folders_header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            Text(
              text = "Folders  ·  ${uiState.folders.size}",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp),
            )
          }
          items(items = uiState.folders, key = { "folder_" + it.uri }) { folder ->
            LibItem(
              isList = isList,
              title = {
                Text(
                  text = folder.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              subtitle = {
                Text(
                  text = "${folder.totalChildren} items",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              thumbnailContent = {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.fillMaxSize()
                      .clip(RoundedCornerShape(ThumbnailCornerRadius))
                      .background(MaterialTheme.colorScheme.secondaryContainer),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.folder),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                  )
                }
              },
              fillMaxWidth = true,
              modifier =
                Modifier.fillMaxWidth().clickable {
                  navController.navigate(
                    "spotify_folder/${Uri.encode(folder.uri)}?title=${Uri.encode(folder.name)}",
                  )
                },
            )
          }
        }

        if (uiState.albums.isNotEmpty()) {
          item(
            key = "albums_header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            Text(
              text = "Albums  ·  ${uiState.albums.size}",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp),
            )
          }
          items(items = uiState.albums, key = { "album_" + it.id }) { album ->
            val cover = album.images.firstOrNull()?.url
            LibItem(
              isList = isList,
              title = {
                Text(
                  text = album.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              subtitle = {
                Text(
                  text = album.artists.joinToString { it.name },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              thumbnailContent = {
                AsyncImage(
                  model = cover,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.fillMaxSize()
                      .clip(RoundedCornerShape(ThumbnailCornerRadius))
                      .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
              },
              fillMaxWidth = true,
              modifier =
                Modifier.fillMaxWidth().clickable {
                  navController.navigate(
                    "spotify_album/${album.id}?title=${Uri.encode(album.name)}&cover=${Uri.encode(cover.orEmpty())}",
                  )
                },
            )
          }
        }

        if (uiState.artists.isNotEmpty()) {
          item(
            key = "artists_header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            Text(
              text = "Artists  ·  ${uiState.artists.size}",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp),
            )
          }
          items(items = uiState.artists, key = { "artist_" + it.id }) { artist ->
            LibItem(
              isList = isList,
              title = {
                Text(
                  text = artist.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              subtitle = {
                Text(
                  text = "Artist",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              thumbnailContent = {
                AsyncImage(
                  model = artist.images.firstOrNull()?.url,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.fillMaxSize()
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
              },
              fillMaxWidth = true,
              modifier =
                Modifier.fillMaxWidth().clickable {
                  navController.navigate("search/${Uri.encode(artist.name)}")
                },
            )
          }
        }
      }
    }
    if (selectionMode) {
      com.aria.music.ui.component.PlaylistSelectionBar(
        selectedCount = selectedIds.size,
        onSelectAll = {
          val all = sortedPlaylists.map { "spotify:" + it.id }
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
  folderToDelete?.let { folder ->
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { folderToDelete = null },
      title = { Text("Delete \"${folder.name}\"?") },
      text = { Text("Only the folder is removed. Its playlists go back to your library.") },
      confirmButton = {
        androidx.compose.material3.TextButton(
          onClick = {
            foldersVm.deleteFolder(folder.id)
            folderToDelete = null
          },
        ) {
          Text(stringResource(R.string.delete))
        }
      },
      dismissButton = {
        androidx.compose.material3.TextButton(onClick = { folderToDelete = null }) {
          Text(stringResource(android.R.string.cancel))
        }
      },
    )
  }
}

@Composable
private fun SpotifyEmptyState(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 72.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.size(88.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_spotify),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(44.dp),
      )
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = stringResource(R.string.spotify_empty_title),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = stringResource(R.string.spotify_empty_desc),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
internal fun SpotifyConnectBanner(
  isRefreshing: Boolean,
  onConnect: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val rotation = remember { Animatable(0f) }

  LaunchedEffect(isRefreshing) {
    if (isRefreshing) {
      while (isRefreshing) {
        rotation.animateTo(
          targetValue = rotation.value + 360f,
          animationSpec = tween(durationMillis = 700, easing = LinearEasing),
        )
      }
      rotation.snapTo(rotation.value % 360f)
    }
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(68.dp).clip(CircleShape).background(Color(0xFF1DB954).copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_spotify),
          contentDescription = null,
          tint = Color(0xFF1DB954),
          modifier = Modifier.size(38.dp),
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = stringResource(R.string.spotify_live_library),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = stringResource(R.string.spotify_live_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(24.dp))

      Button(
        onClick = onConnect,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Text(
          text = stringResource(R.string.spotify_connect_account),
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier =
          Modifier.clip(CircleShape)
            .clickable(enabled = !isRefreshing, onClick = onRefresh)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.cached),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = rotation.value },
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.spotify_already_connected_refresh),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }
  }
}

@Composable
private fun SpotifyProfileHeader(
  accountName: String,
  avatarUrl: String?,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val rotation = remember { Animatable(0f) }
  var spinRequested by remember { mutableStateOf(false) }

  LaunchedEffect(isRefreshing, spinRequested) {
    if (isRefreshing || spinRequested) {
      while (isRefreshing || spinRequested) {
        spinRequested = false
        rotation.animateTo(
          targetValue = rotation.value + 360f,
          animationSpec = tween(durationMillis = 700, easing = LinearEasing),
        )
      }
      rotation.snapTo(rotation.value % 360f)
    }
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        if (!avatarUrl.isNullOrBlank()) {
          AsyncImage(
            model = avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(44.dp).clip(CircleShape),
          )
        } else {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              painter = painterResource(R.drawable.person),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(24.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column {
          Text(
            text = accountName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF1DB954)),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Spotify Connected",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      IconButton(
        onClick = {
          spinRequested = true
          onRefresh()
        },
      ) {
        Icon(
          painter = painterResource(R.drawable.cached),
          contentDescription = "Refresh",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.graphicsLayer { rotationZ = rotation.value },
        )
      }
    }
  }
}

/** A library tile: a grid cell, or a compact row when the list view is chosen. */
@Composable
private fun LibItem(
  isList: Boolean,
  title: @Composable () -> Unit,
  subtitle: @Composable () -> Unit,
  thumbnailContent: @Composable androidx.compose.foundation.layout.BoxWithConstraintsScope.() -> Unit,
  modifier: Modifier = Modifier,
  badges: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
  fillMaxWidth: Boolean = false,
) {
  if (isList) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
      androidx.compose.foundation.layout.BoxWithConstraints(Modifier.size(56.dp)) {
        thumbnailContent()
      }
      Spacer(Modifier.width(14.dp))
      Column(Modifier.weight(1f)) {
        title()
        subtitle()
      }
      Row(verticalAlignment = Alignment.CenterVertically) { badges() }
    }
  } else {
    GridItem(
      title = title,
      subtitle = subtitle,
      badges = badges,
      thumbnailContent = thumbnailContent,
      fillMaxWidth = fillMaxWidth,
      modifier = modifier,
    )
  }
}
