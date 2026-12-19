package com.aria.music.ui.screens.library

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.aria.music.constants.SpotifySpDcKey
import com.aria.music.spotify.Spotify
import com.aria.music.spotify.models.SpotifyPlaylist
import com.aria.music.spotifyimport.SpotifyImportRepository
import com.aria.music.utils.dataStore
import com.aria.music.utils.reportException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SpotifyLibraryUiState(
  val isAuthenticated: Boolean = false,
  val accountName: String? = null,
  val avatarUrl: String? = null,
  val playlists: List<SpotifyPlaylist> = emptyList(),
  val folders: List<com.aria.music.spotify.models.SpotifyLibraryFolder> = emptyList(),
  val albums: List<com.aria.music.spotify.models.SpotifyAlbum> = emptyList(),
  val artists: List<com.aria.music.spotify.models.SpotifyArtist> = emptyList(),
  val likedSongsCount: Int? = null,
  val isLoading: Boolean = false,
  val error: String? = null,
)

@HiltViewModel
class LibrarySpotifyViewModel
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val spotifyImportRepository: SpotifyImportRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(SpotifyLibraryUiState(isLoading = true))
  val uiState: StateFlow<SpotifyLibraryUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      context.dataStore.data
        .map { prefs -> prefs[SpotifySpDcKey].orEmpty() }
        .distinctUntilChanged()
        .collect {
          loadLibrary()
        }
    }
  }

  fun refresh() {
    loadLibrary(forceRefresh = true)
  }

  fun loadLibrary(forceRefresh: Boolean = false) {
    viewModelScope.launch {
      fetchLibrary()
    }
  }

  suspend fun refreshAndAwait(): Boolean = fetchLibrary()

  private val fetchMutex = kotlinx.coroutines.sync.Mutex()

  private data class LibraryLists(
    val playlists: List<com.aria.music.spotify.models.SpotifyPlaylist>,
    val root: List<com.aria.music.spotify.models.SpotifyLibraryItem>?,
    val albums: List<com.aria.music.spotify.models.SpotifyAlbum>,
    val artists: List<com.aria.music.spotify.models.SpotifyArtist>,
  )

  /** One fetch at a time: the init collector and the resume refresh used to run it twice. */
  private suspend fun fetchLibrary(): Boolean {
    if (fetchMutex.isLocked) return _uiState.value.isAuthenticated
    return fetchMutex.withLock { fetchLibraryInternal() }
  }

  private suspend fun fetchLibraryInternal(): Boolean =
    withContext(Dispatchers.IO) {
      _uiState.update { it.copy(isLoading = true, error = null) }
      try {
        val session = spotifyImportRepository.restoreSession()
        if (!session.isAuthenticated) {
          _uiState.update {
            it.copy(
              isAuthenticated = false,
              isLoading = false,
              accountName = null,
              avatarUrl = null,
              playlists = emptyList(),
              folders = emptyList(),
              albums = emptyList(),
              artists = emptyList(),
              likedSongsCount = null,
            )
          }
          return@withContext false
        }

        // Fetch liked songs count
        val likedResult = runCatching {
          Spotify.likedSongs(limit = 1, offset = 0).getOrNull()?.total
        }
        val likedCount = likedResult.getOrNull()

        // Fetch everything, page by page: every playlist (including folder contents and
        // Blends), every saved album and every followed artist.
        suspend fun <T> loadAll(
          first: Boolean,
          page: suspend (offset: Int) -> Result<com.aria.music.spotify.models.SpotifyPaging<T>>,
        ): List<T> {
          val out = ArrayList<T>()
          var offset = 0
          var guard = 0
          while (guard++ < 80) {
            val result = page(offset)
            val paging = if (first) result.getOrThrow() else result.getOrNull() ?: break
            if (paging.items.isEmpty() && offset >= paging.total) break
            out += paging.items
            offset += 50
            if (offset >= paging.total) break
          }
          return out
        }
        // The four lists are independent: fetch them at the same time.
        val (playlists, root, albums, artists) =
          kotlinx.coroutines.coroutineScope {
            val playlistsJob = async {
              loadAll(true) { Spotify.myPlaylists(limit = 50, offset = it) }.distinctBy { it.id }
            }
            // Mirror the user's folders: top level playlists plus folder tiles. If the folder view
            // can't be read, fall back to the flat list so nothing is ever hidden.
            val rootJob = async {
              runCatching {
                  loadAll(true) { Spotify.myLibraryNode(folderUri = null, limit = 50, offset = it) }
                }
                .getOrNull()
            }
            val albumsJob = async {
              loadAll(false) { Spotify.myAlbums(limit = 50, offset = it) }.distinctBy { it.id }
            }
            val artistsJob = async {
              loadAll(false) { Spotify.myArtists(limit = 50, offset = it) }.distinctBy { it.id }
            }
            LibraryLists(playlistsJob.await(), rootJob.await(), albumsJob.await(), artistsJob.await())
          }
        val folders =
          root?.filterIsInstance<com.aria.music.spotify.models.SpotifyLibraryItem.Folder>()
            ?.map { it.folder }
            .orEmpty()
        val shownPlaylists =
          if (folders.isNotEmpty() && root != null) {
            root
              .filterIsInstance<com.aria.music.spotify.models.SpotifyLibraryItem.Playlist>()
              .map { it.playlist }
              .distinctBy { it.id }
          } else {
            playlists
          }

        _uiState.update {
          it.copy(
            isAuthenticated = true,
            accountName = session.accountName,
            avatarUrl = session.accountAvatarUrl,
            playlists = shownPlaylists,
            folders = folders,
            albums = albums,
            artists = artists,
            likedSongsCount = likedCount ?: it.likedSongsCount,
            isLoading = false,
            error = null,
          )
        }
        true
      } catch (e: Exception) {
        reportException(e)
        _uiState.update {
          it.copy(
            isLoading = false,
            error = e.message ?: "Failed to load Spotify library",
          )
        }
        false
      }
    }
}
