package com.aria.music.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.R
import com.aria.music.constants.GridItemSize
import com.aria.music.constants.GridItemsSizeKey
import com.aria.music.constants.GridThumbnailHeight
import com.aria.music.constants.LibraryViewType
import com.aria.music.constants.PlaylistViewTypeKey
import com.aria.music.ui.component.DeletePlaylistsDialog
import com.aria.music.ui.component.EmptyPlaceholder
import com.aria.music.ui.component.FolderNameDialog
import com.aria.music.ui.component.LibraryPlaylistGridItem
import com.aria.music.ui.component.LibraryPlaylistListItem
import com.aria.music.ui.component.LocalMenuState
import com.aria.music.ui.component.PlaylistSelectionBar
import com.aria.music.ui.component.SelectablePlaylistGridItem
import com.aria.music.ui.component.SelectablePlaylistListItem
import com.aria.music.ui.component.SelectionAction
import com.aria.music.utils.rememberEnumPreference
import com.aria.music.viewmodels.LibraryPlaylistsViewModel

/** Shows the playlists inside one user-created playlist folder. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlaylistFolderScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  folderId: String,
  viewModel: LibraryPlaylistsViewModel = hiltViewModel(),
) {
  val menuState = LocalMenuState.current
  val coroutineScope = rememberCoroutineScope()

  val folders by viewModel.folders.collectAsState()
  val folder = folders.firstOrNull { it.id == folderId }
  val playlists by
    remember(folderId) { viewModel.playlistsInFolder(folderId) }
      .collectAsState(initial = emptyList())

  val foldersVm: com.aria.music.viewmodels.LibraryFoldersViewModel = hiltViewModel()
  val folderMaps by foldersVm.maps.collectAsState()
  val spotifyIds =
    folderMaps
      .filter { it.folderId == folderId && it.playlistId.startsWith("spotify:") }
      .map { it.playlistId.removePrefix("spotify:") }
  var spotifyMembers by remember {
    mutableStateOf<List<com.aria.music.spotify.models.SpotifyPlaylist>>(emptyList())
  }
  androidx.compose.runtime.LaunchedEffect(spotifyIds) {
    spotifyMembers =
      if (spotifyIds.isEmpty()) emptyList()
      else
        com.aria.music.spotify.Spotify.myPlaylists(limit = 50).getOrNull()?.items.orEmpty()
          .filter { it.id in spotifyIds }
  }
  val spotifyRow: @Composable (com.aria.music.spotify.models.SpotifyPlaylist) -> Unit = { p ->
    val cover = com.aria.music.spotify.SpotifyMapper.getPlaylistThumbnail(p)
    androidx.compose.foundation.layout.Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        Modifier.fillMaxWidth()
          .combinedClickable(
            onClick = {
              navController.navigate(
                "spotify_playlist/${p.id}?title=${android.net.Uri.encode(p.name)}&cover=${android.net.Uri.encode(cover.orEmpty())}",
              )
            },
            onLongClick = { foldersVm.removeFromFolder(listOf("spotify:" + p.id)) },
          )
          .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
      coil3.compose.AsyncImage(
        model = cover,
        contentDescription = null,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
      )
      androidx.compose.foundation.layout.Spacer(Modifier.size(14.dp))
      Column {
        Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          "Spotify  ·  hold to remove from folder",
          style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
          color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  val viewType by rememberEnumPreference(PlaylistViewTypeKey, LibraryViewType.GRID)
  val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)

  var selectionMode by remember { mutableStateOf(false) }
  val selectedIds = remember { mutableStateListOf<String>() }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var showRenameDialog by remember { mutableStateOf(false) }

  fun exitSelection() {
    selectionMode = false
    selectedIds.clear()
  }

  fun toggleSelected(id: String) {
    if (id in selectedIds) selectedIds.remove(id) else selectedIds.add(id)
  }

  BackHandler(enabled = selectionMode) { exitSelection() }

  Box(modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
    val contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    if (playlists.isEmpty() && spotifyMembers.isEmpty()) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().padding(contentPadding),
      ) {
        EmptyPlaceholder(
          icon = R.drawable.folder,
          text = "This folder is empty.\nSelect playlists in your library and move them here.",
        )
      }
    } else {
      when (viewType) {
        LibraryViewType.LIST ->
          LazyColumn(contentPadding = contentPadding) {
            items(spotifyMembers, key = { "sp_" + it.id }) { spotifyRow(it) }
            items(playlists, key = { it.id }) { playlist ->
              if (selectionMode) {
                SelectablePlaylistListItem(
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
        LibraryViewType.GRID ->
          LazyVerticalGrid(
            columns =
              GridCells.Adaptive(
                minSize =
                  GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp,
              ),
            contentPadding = contentPadding,
          ) {
            items(
              spotifyMembers,
              key = { "sp_" + it.id },
              span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
            ) { spotifyRow(it) }
            items(playlists, key = { it.id }) { playlist ->
              if (selectionMode) {
                SelectablePlaylistGridItem(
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
      }
    }

    if (selectionMode) {
      PlaylistSelectionBar(
        selectedCount = selectedIds.size,
        onSelectAll = {
          val all = playlists.map { it.id }
          if (selectedIds.containsAll(all)) selectedIds.clear()
          else {
            selectedIds.clear()
            selectedIds.addAll(all)
          }
        },
        onClose = { exitSelection() },
        actions =
          listOf(
            SelectionAction(R.drawable.remove, "Remove from folder") {
              viewModel.removeFromFolder(selectedIds.toList())
              exitSelection()
            },
            SelectionAction(R.drawable.delete, "Delete") { showDeleteDialog = true },
          ),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(
              LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
            ),
      )
    }
  }

  TopAppBar(
    title = {
      Text(
        text = folder?.name ?: "",
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    navigationIcon = {
      IconButton(onClick = { if (selectionMode) exitSelection() else navController.navigateUp() }) {
        Icon(painter = painterResource(R.drawable.arrow_back), contentDescription = "Back")
      }
    },
    actions = {
      IconButton(onClick = { showRenameDialog = true }) {
        Icon(painter = painterResource(R.drawable.edit), contentDescription = "Rename folder")
      }
      if (playlists.isNotEmpty()) {
        IconButton(onClick = { if (selectionMode) exitSelection() else selectionMode = true }) {
          Icon(
            painter =
              painterResource(if (selectionMode) R.drawable.close else R.drawable.select_all),
            contentDescription = "Select playlists",
          )
        }
      }
    },
    scrollBehavior = scrollBehavior,
  )

  if (showDeleteDialog) {
    val toDelete = playlists.filter { it.id in selectedIds }
    DeletePlaylistsDialog(
      playlists = toDelete,
      onDismiss = { showDeleteDialog = false },
      onConfirm = {
        viewModel.deletePlaylists(toDelete)
        showDeleteDialog = false
        exitSelection()
      },
    )
  }

  if (showRenameDialog && folder != null) {
    FolderNameDialog(
      title = "Rename folder",
      initialName = folder.name,
      onDismiss = { showRenameDialog = false },
      onDone = { name ->
        viewModel.renameFolder(folder.id, name)
        showRenameDialog = false
      },
    )
  }
}
