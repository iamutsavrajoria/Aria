package com.aria.music.viewmodels

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.innertube.YouTube
import com.music.innertube.models.filterExplicit
import com.music.innertube.models.filterVideoSongs
import com.music.innertube.models.filterYoutubeShorts
import com.music.innertube.pages.ArtistPage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.aria.music.applecanvas.AppleMusicCanvasProvider
import com.aria.music.constants.HideExplicitKey
import com.aria.music.constants.HideVideoSongsKey
import com.aria.music.constants.HideYoutubeShortsKey
import com.aria.music.db.MusicDatabase
import com.aria.music.extensions.filterExplicit
import com.aria.music.extensions.filterExplicitAlbums
import com.aria.music.extensions.filterVideoSongs as filterVideoSongsLocal
import com.aria.music.utils.dataStore
import com.aria.music.utils.get
import com.aria.music.utils.reportException
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArtistViewModel
@Inject
constructor(
  @ApplicationContext private val context: Context,
  database: MusicDatabase,
  savedStateHandle: SavedStateHandle,
) : ViewModel() {
  val artistId = savedStateHandle.get<String>("artistId")!!
  var artistPage by mutableStateOf<ArtistPage?>(null)
  var loadFailed by mutableStateOf(false)

  private val _artistVideoUrl = MutableStateFlow<String?>(null)
  val artistVideoUrl: StateFlow<String?> = _artistVideoUrl

  private val _artistVideoSong = MutableStateFlow<com.music.innertube.models.SongItem?>(null)
  val artistVideoSong: StateFlow<com.music.innertube.models.SongItem?> = _artistVideoSong

  val libraryArtist = database.artist(artistId).stateIn(viewModelScope, SharingStarted.Lazily, null)
  val librarySongs =
    context.dataStore.data
      .map {
        ((try {
          it[HideExplicitKey]
        } catch (e: Exception) {
          null
        }) ?: false) to
          ((try {
            it[HideVideoSongsKey]
          } catch (e: Exception) {
            null
          }) ?: false)
      }
      .distinctUntilChanged()
      .flatMapLatest { (hideExplicit, hideVideoSongs) ->
        database.artistSongsPreview(artistId).map {
          it.filterExplicit(hideExplicit).filterVideoSongsLocal(hideVideoSongs)
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
  val libraryAlbums =
    context.dataStore.data
      .map {
        (try {
          it[HideExplicitKey]
        } catch (e: Exception) {
          null
        }) ?: false
      }
      .distinctUntilChanged()
      .flatMapLatest { hideExplicit ->
        database.artistAlbumsPreview(artistId).map { it.filterExplicitAlbums(hideExplicit) }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  init {
    // Shown straight away on a return visit; the fresh page replaces it when it arrives.
    cache[artistId]?.let { artistPage = it }

    viewModelScope.launch {
      context.dataStore.data
        .map {
          Triple(
            (try {
              it[HideExplicitKey]
            } catch (e: Exception) {
              null
            }) ?: false,
            (try {
              it[HideVideoSongsKey]
            } catch (e: Exception) {
              null
            }) ?: false,
            (try {
              it[HideYoutubeShortsKey]
            } catch (e: Exception) {
              null
            }) ?: false,
          )
        }
        .distinctUntilChanged()
        .collect { fetchArtistsFromYTM() }
    }
  }

  fun fetchArtistsFromYTM() {
    if (artistId.startsWith("LOCAL_ARTIST_")) return
    loadFailed = false
    viewModelScope.launch {
      val hideExplicit = context.dataStore.get(HideExplicitKey, false)
      val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
      val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
      YouTube.artist(artistId)
        .onSuccess { page ->
          val filteredSections =
            page.sections
              .map { section ->
                section.copy(
                  items =
                    section.items
                      .filterExplicit(hideExplicit)
                      .filterVideoSongs(hideVideoSongs)
                      .filterYoutubeShorts(hideYoutubeShorts),
                )
              }
              .filter { section -> section.items.isNotEmpty() }

          artistPage = page.copy(sections = filteredSections)
          artistPage?.let { if (cache.size > 30) cache.clear(); cache[artistId] = it }

          val topSongsSection =
            page.sections.find { it.items.firstOrNull() is com.music.innertube.models.SongItem }
          // The first top song with an Apple Music canvas, a short looping video made to stand
          // behind the song: the search went on through every song, so the video and the song it
          // plays were those of the last one found. A YouTube music video is not used: cropped to
          // the header it showed stretched, letterboxed frames, and it streamed a whole video.
          // Only the first few songs are tried, so a long run of misses does not keep the
          // network busy while the page is being opened.
          topSongsSection?.items?.take(4)?.forEach { item ->
            if (_artistVideoUrl.value != null) return@forEach
            if (item is com.music.innertube.models.SongItem) {
              val canvasUrl =
                AppleMusicCanvasProvider.getBySongArtist(
                    song = item.title,
                    artist = page.artist?.title ?: "",
                  )
                  ?.preferredAnimationUrl

              if (canvasUrl != null) {
                _artistVideoUrl.value = canvasUrl
                _artistVideoSong.value = item
                return@forEach
              }
            }
          }
        }
        .onFailure {
          reportException(it)
          if (artistPage == null) loadFailed = true
        }
    }
  }

  private companion object {
    val cache = java.util.concurrent.ConcurrentHashMap<String, ArtistPage>()
  }
}
