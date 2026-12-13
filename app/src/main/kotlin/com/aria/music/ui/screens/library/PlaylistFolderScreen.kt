package com.aria.music.ui.screens.library

import com.aria.music.ui.component.GlassIconButton

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
@OptIn(ExperimentalMaterial3Api::class)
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

    if (playlists.isEmpty()) {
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
      GlassIconButton(onClick = { if (selectionMode) exitSelection() else navController.navigateUp() }) {
        Icon(painter = painterResource(R.drawable.arrow_back), contentDescription = "Back")
      }
    },
    actions = {
      GlassIconButton(onClick = { showRenameDialog = true }) {
        Icon(painter = painterResource(R.drawable.edit), contentDescription = "Rename folder")
      }
      if (playlists.isNotEmpty()) {
        GlassIconButton(onClick = { if (selectionMode) exitSelection() else selectionMode = true }) {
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
