package com.aria.music.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aria.music.db.MusicDatabase
import com.aria.music.db.entities.PlaylistFolderEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FolderSource { ARIA, YOUTUBE, SPOTIFY }

const val SPOTIFY_FOLDER_PREFIX = "spotify:"

/**
 * Folders that can hold Aria, YouTube Music and Spotify playlists. A folder shows on the tab of
 * its members' source when they all come from one source; a mixed (or empty) folder shows on Aria.
 */
@HiltViewModel
class LibraryFoldersViewModel @Inject constructor(val database: MusicDatabase) : ViewModel() {
  val folders =
    database.playlistFolderDao.folders().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  val maps =
    database.playlistFolderDao.folderMaps().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  private val roomSources =
    database.playlistsByCreateDateAsc().combine(maps) { playlists, _ ->
      playlists.associate { it.id to if (it.playlist.browseId == null) FolderSource.ARIA else FolderSource.YOUTUBE }
    }

  /** Folder id -> the one tab it belongs on. */
  val folderSources =
    combine(folders, maps, roomSources) { folders, maps, rooms ->
        folders.associate { folder ->
          val sources =
            maps.filter { it.folderId == folder.id }
              .mapNotNull {
                if (it.playlistId.startsWith(SPOTIFY_FOLDER_PREFIX)) FolderSource.SPOTIFY
                else rooms[it.playlistId]
              }
              .toSet()
          folder.id to (if (sources.size == 1) sources.first() else FolderSource.ARIA)
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

  /** Folder id -> how many playlists are in it. */
  val counts =
    maps.combine(roomSources) { maps, rooms ->
        maps
          .filter { it.playlistId.startsWith(SPOTIFY_FOLDER_PREFIX) || it.playlistId in rooms }
          .groupingBy { it.folderId }
          .eachCount()
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

  /** Every playlist id that lives inside a folder (these are hidden from the main list). */
  val hiddenIds =
    combine(folders, maps) { folders, maps ->
        val ids = folders.mapTo(HashSet()) { it.id }
        maps.filter { it.folderId in ids }.mapTo(HashSet()) { it.playlistId }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptySet())

  fun createFolder(name: String, playlistIds: List<String>) {
    viewModelScope.launch(Dispatchers.IO) {
      val folder = PlaylistFolderEntity(name = name.trim())
      database.playlistFolderDao.insert(folder)
      if (playlistIds.isNotEmpty()) database.playlistFolderDao.moveToFolder(playlistIds, folder.id)
    }
  }

  fun renameFolder(folderId: String, name: String) {
    viewModelScope.launch(Dispatchers.IO) { database.playlistFolderDao.rename(folderId, name.trim()) }
  }

  fun deleteFolder(folderId: String) {
    viewModelScope.launch(Dispatchers.IO) { database.playlistFolderDao.deleteFolder(folderId) }
  }

  fun removeFromFolder(ids: List<String>) {
    viewModelScope.launch(Dispatchers.IO) { database.playlistFolderDao.removeFromFolders(ids) }
  }
}
