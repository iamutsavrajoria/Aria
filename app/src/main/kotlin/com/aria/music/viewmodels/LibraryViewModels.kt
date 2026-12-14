@file:OptIn(ExperimentalCoroutinesApi::class)

package com.aria.music.viewmodels

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.innertube.YouTube
import com.aria.music.utils.PodcastProgress
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.pages.HomePage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.aria.music.constants.AlbumFilter
import com.aria.music.constants.AlbumFilterKey
import com.aria.music.constants.AlbumSortDescendingKey
import com.aria.music.constants.AlbumSortType
import com.aria.music.constants.AlbumSortTypeKey
import com.aria.music.constants.ArtistFilter
import com.aria.music.constants.ArtistFilterKey
import com.aria.music.constants.ArtistSongSortDescendingKey
import com.aria.music.constants.ArtistSongSortType
import com.aria.music.constants.ArtistSongSortTypeKey
import com.aria.music.constants.ArtistSortDescendingKey
import com.aria.music.constants.ArtistSortType
import com.aria.music.constants.ArtistSortTypeKey
import com.aria.music.constants.ExportedSongIdsKey
import com.aria.music.constants.HideExplicitKey
import com.aria.music.constants.HideVideoSongsKey
import com.aria.music.constants.HideYoutubeShortsKey
import com.aria.music.constants.LibraryFilter
import com.aria.music.constants.PlaylistSortDescendingKey
import com.aria.music.constants.PlaylistSortType
import com.aria.music.constants.PlaylistSortTypeKey
import com.aria.music.constants.SongFilter
import com.aria.music.constants.SongFilterKey
import com.aria.music.constants.SongSortDescendingKey
import com.aria.music.constants.SongSortType
import com.aria.music.constants.SongSortTypeKey
import com.aria.music.constants.TopSize
import com.aria.music.db.MusicDatabase
import com.aria.music.db.entities.PlaylistFolderEntity
import com.aria.music.db.entities.Playlist
import com.aria.music.extensions.filterExplicit
import com.aria.music.extensions.filterExplicitAlbums
import com.aria.music.extensions.filterVideoSongs
import com.aria.music.extensions.filterYoutubeShorts
import com.aria.music.extensions.toEnum
import com.aria.music.playback.DownloadUtil
import com.aria.music.utils.EpisodeDates
import com.aria.music.utils.PodcastShowStore
import com.aria.music.utils.SyncUtils
import com.aria.music.utils.dataStore
import com.aria.music.utils.reportException
import java.time.Duration
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LibrarySongsViewModel
@Inject
constructor(
  @ApplicationContext context: Context,
  database: MusicDatabase,
  downloadUtil: DownloadUtil,
  private val syncUtils: SyncUtils,
) : ViewModel() {
  val allSongs =
    context.dataStore.data
      .map {
        Triple(
          Triple(
            (try {
                it[SongFilterKey]
              } catch (e: Exception) {
                null
              })
              .toEnum(SongFilter.LIKED),
            (try {
                it[SongSortTypeKey]
              } catch (e: Exception) {
                null
              })
              .toEnum(SongSortType.CREATE_DATE),
            ((try {
              it[SongSortDescendingKey]
            } catch (e: Exception) {
              null
            }) ?: true),
          ),
          (try {
            it[ExportedSongIdsKey]
          } catch (e: Exception) {
            null
          }) ?: "",
          Pair(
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
          ),
        )
      }
      .distinctUntilChanged()
      .flatMapLatest { (filterSort, exportedSongIds, hideConfig) ->
        val (filter, sortType, descending) = filterSort
        val (hideExplicit, hideVideoSongs) = hideConfig
        when (filter) {
          SongFilter.LIBRARY ->
            database.songs(sortType, descending).map {
              it.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs)
            }
          SongFilter.LIKED ->
            database.likedSongs(sortType, descending).map {
              it.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs)
            }
          SongFilter.DOWNLOADED ->
            database.downloadedSongs(sortType, descending).map {
              it.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs)
            }
          SongFilter.UPLOADED ->
            database.uploadedSongs(sortType, descending).map {
              it.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs)
            }
          SongFilter.EXPORTED -> {
            val ids = exportedSongIds.split(",").filter { it.isNotBlank() }
            database.getSongsByIdsFlow(ids).map {
              it.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs)
            }
          }
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  fun syncLikedSongs() {
    viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedSongs() }
  }

  fun syncLibrarySongs() {
    viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLibrarySongs() }
  }

  fun syncUploadedSongs() {
    viewModelScope.launch(Dispatchers.IO) { syncUtils.syncUploadedSongs() }
  }
}

@HiltViewModel
class LibraryArtistsViewModel
@Inject
constructor(
  @ApplicationContext context: Context,
  database: MusicDatabase,
  private val syncUtils: SyncUtils,
) : ViewModel() {
  val allArtists =
    context.dataStore.data
      .map {
        Triple(
          (try {
              it[ArtistFilterKey]
            } catch (e: Exception) {
              null
            })
            .toEnum(ArtistFilter.LIKED),
          (try {
              it[ArtistSortTypeKey]
            } catch (e: Exception) {
              null
            })
            .toEnum(ArtistSortType.CREATE_DATE),
          (try {
            it[ArtistSortDescendingKey]
          } catch (e: Exception) {
            null
          }) ?: true,
        )
      }
      .distinctUntilChanged()
      .flatMapLatest { (filter, sortType, descending) ->
        when (filter) {
          ArtistFilter.LIKED -> database.artistsBookmarked(sortType, descending)
          ArtistFilter.LIBRARY -> database.artists(sortType, descending)
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  fun sync() {
    viewModelScope.launch(Dispatchers.IO) { syncUtils.syncArtistsSubscriptions() }
  }

  init {
    viewModelScope.launch(Dispatchers.IO) {
      allArtists.collect { artists ->
        artists
          .map { it.artist }
          .filter {
            !it.isLocal &&
              !it.id.startsWith("LOCAL_ARTIST_") &&
              (it.thumbnailUrl == null ||
                Duration.between(it.lastUpdateTime, LocalDateTime.now()) > Duration.ofDays(10))
          }
          .forEach { artist ->
            YouTube.artist(artist.id).onSuccess { artistPage ->
              database.query { update(artist, artistPage) }
            }
          }
      }
    }
  }
}

@HiltViewModel
class LibraryAlbumsViewModel
@Inject
constructor(
  @ApplicationContext context: Context,
  database: MusicDatabase,
  private val syncUtils: SyncUtils,
) : ViewModel() {
  val allAlbums =
    context.dataStore.data
      .map {
        Pair(
          Triple(
            (try {
                it[AlbumFilterKey]
              } catch (e: Exception) {
                null
              })
              .toEnum(AlbumFilter.LIKED),
            (try {
                it[AlbumSortTypeKey]
              } catch (e: Exception) {
                null
              })
              .toEnum(AlbumSortType.CREATE_DATE),
            (try {
              it[AlbumSortDescendingKey]
            } catch (e: Exception) {
              null
            }) ?: true,
          ),
          (try {
            it[HideExplicitKey]
          } catch (e: Exception) {
            null
          }) ?: false,
        )
      }
      .distinctUntilChanged()
      .flatMapLatest { (filterSort, hideExplicit) ->
        val (filter, sortType, descending) = filterSort
        when (filter) {
          AlbumFilter.LIKED ->
            database.albumsLiked(sortType, descending).map { it.filterExplicitAlbums(hideExplicit) }
          AlbumFilter.LIBRARY ->
            database.albums(sortType, descending).map { it.filterExplicitAlbums(hideExplicit) }
          AlbumFilter.UPLOADED ->
            database.albumsUploaded(sortType, descending).map {
              it.filterExplicitAlbums(hideExplicit)
            }
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  fun sync() {
    viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedAlbums() }
  }

  init {
    viewModelScope.launch(Dispatchers.IO) {
      allAlbums.collect { albums ->
        albums
          .filter {
            !it.album.isLocal && !it.id.startsWith("LOCAL_ALBUM_") && it.album.songCount == 0
          }
          .forEach { album ->
            YouTube.album(album.id)
              .onSuccess { albumPage ->
                database.query { update(album.album, albumPage, album.artists) }
              }
              .onFailure {
                reportException(it)
                if (it.message?.contains("NOT_FOUND") == true) {
                  database.query { delete(album.album) }
                }
              }
          }
      }
    }
  }
}

@HiltViewModel
class LibraryPlaylistsViewModel
@Inject
constructor(
  @ApplicationContext context: Context,
  private val database: MusicDatabase,
  private val syncUtils: SyncUtils,
) : ViewModel() {
  val allPlaylists =
    context.dataStore.data
      .map {
        Triple(
          (try {
              it[PlaylistSortTypeKey]
            } catch (e: Exception) {
              null
            })
            .toEnum(PlaylistSortType.CREATE_DATE),
          (try {
            it[PlaylistSortDescendingKey]
          } catch (e: Exception) {
            null
          }) ?: true,
          (try {
            it[HideYoutubeShortsKey]
          } catch (e: Exception) {
            null
          }) ?: false,
        )
      }
      .distinctUntilChanged()
      .flatMapLatest { (sortType, descending, hideYoutubeShorts) ->
        database.playlists(sortType, descending).map { it.filterYoutubeShorts(hideYoutubeShorts) }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  fun sync() {
    viewModelScope.launch(Dispatchers.IO) { syncUtils.syncSavedPlaylists() }
  }

  // ── Folders ──────────────────────────────────────────────────────────

  val folders =
    database.playlistFolderDao
      .folders()
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  private val folderMaps =
    database.playlistFolderDao
      .folderMaps()
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  /** Number of (existing) playlists in each folder, keyed by folder id. */
  val folderPlaylistCounts =
    combine(allPlaylists, folderMaps) { playlists, maps ->
        val ids = playlists.mapTo(HashSet()) { it.id }
        maps.filter { it.playlistId in ids }.groupingBy { it.folderId }.eachCount()
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

  /** Playlists that are not inside any folder. */
  val topLevelPlaylists =
    combine(allPlaylists, folderMaps, folders) { playlists, maps, folders ->
        val folderIds = folders.mapTo(HashSet()) { it.id }
        val inFolder = maps.filter { it.folderId in folderIds }.mapTo(HashSet()) { it.playlistId }
        playlists.filterNot { it.id in inFolder }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  fun playlistsInFolder(folderId: String) =
    combine(allPlaylists, folderMaps) { playlists, maps ->
      val ids = maps.filter { it.folderId == folderId }.mapTo(HashSet()) { it.playlistId }
      playlists.filter { it.id in ids }
    }

  fun createFolder(name: String, playlistIds: List<String> = emptyList()) {
    viewModelScope.launch(Dispatchers.IO) {
      val folder = PlaylistFolderEntity(name = name.trim())
      database.playlistFolderDao.insert(folder)
      if (playlistIds.isNotEmpty()) database.playlistFolderDao.moveToFolder(playlistIds, folder.id)
    }
  }

  fun moveToFolder(playlistIds: List<String>, folderId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      database.playlistFolderDao.moveToFolder(playlistIds, folderId)
    }
  }

  fun removeFromFolder(playlistIds: List<String>) {
    viewModelScope.launch(Dispatchers.IO) {
      database.playlistFolderDao.removeFromFolders(playlistIds)
    }
  }

  fun renameFolder(folderId: String, name: String) {
    viewModelScope.launch(Dispatchers.IO) {
      database.playlistFolderDao.rename(folderId, name.trim())
    }
  }

  fun deleteFolder(folderId: String) {
    viewModelScope.launch(Dispatchers.IO) { database.playlistFolderDao.deleteFolder(folderId) }
  }

  /**
   * Deletes several playlists at once. Mirrors the single-playlist delete in PlaylistMenu,
   * including removing it from the YouTube Music account when it is synced there.
   */
  fun deletePlaylists(playlists: List<Playlist>) {
    viewModelScope.launch(Dispatchers.IO) {
      database.transaction {
        playlists.forEach { playlist ->
          if (playlist.playlist.bookmarkedAt != null) update(playlist.playlist.toggleLike())
          delete(playlist.playlist)
        }
      }
      database.playlistFolderDao.removeFromFolders(playlists.map { it.id })
      playlists.forEach { playlist ->
        playlist.playlist.browseId?.let { browseId ->
          runCatching { YouTube.deletePlaylist(browseId) }
        }
      }
    }
  }

  val topValue =
    context.dataStore.data
      .map {
        (try {
          it[TopSize]
        } catch (e: Exception) {
          null
        }) ?: "50"
      }
      .distinctUntilChanged()
}

/**
 * Followed podcast shows (saved playlists known as shows, see [PodcastShowStore]) and their latest
 * episodes, for the Library's Podcast tab and the Home Podcast chip.
 */
@HiltViewModel
class PodcastsViewModel
@Inject
constructor(
  database: MusicDatabase,
  podcastShows: PodcastShowStore,
) : ViewModel() {
  private val followed =
    combine(database.playlists(PlaylistSortType.NAME, false), podcastShows.ids) { playlists, ids ->
      playlists.filter { it.playlist.browseId in ids && it.playlist.bookmarkedAt != null }
    }

  val podcasts = followed.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  /** Last loaded podcast content, kept while the app runs so the tab fills instantly on re-open. */
  private object PodcastCache {
    @Volatile var topShows: List<PlaylistItem> = emptyList()
    @Volatile var topEpisodes: List<SongItem> = emptyList()
    @Volatile var recEpisodes: List<SongItem> = emptyList()
    @Volatile var recShows: List<PlaylistItem> = emptyList()
  }

  val exploreSections = MutableStateFlow<List<HomePage.Section>>(emptyList())

  /** Chart-like shows and episodes from YouTube's podcast shelves, not yet followed. */
  val topShows = MutableStateFlow(PodcastCache.topShows)
  val topEpisodes = MutableStateFlow(PodcastCache.topEpisodes)
  val recEpisodes = MutableStateFlow(PodcastCache.recEpisodes)
  val recShows = MutableStateFlow(PodcastCache.recShows)

  init {
    viewModelScope.launch { topShows.collect { if (it.isNotEmpty()) PodcastCache.topShows = it } }
    viewModelScope.launch { topEpisodes.collect { if (it.isNotEmpty()) PodcastCache.topEpisodes = it } }
    viewModelScope.launch { recEpisodes.collect { if (it.isNotEmpty()) PodcastCache.recEpisodes = it } }
    viewModelScope.launch { recShows.collect { if (it.isNotEmpty()) PodcastCache.recShows = it } }
  }
  val loadFailed = MutableStateFlow(false)
  private var suggestionsFor = ""
  private var sectionsArePodcast = false

  private fun showKey(id: String?) = id?.removePrefix("VL")?.removePrefix("MPSP").orEmpty()

  private val suggestMutex = kotlinx.coroutines.sync.Mutex()

  /** Shows found for one genre page, by genre name. */
  val genreShows = MutableStateFlow<Map<String, List<PlaylistItem>>>(emptyMap())

  private suspend fun searchShows(query: String, limit: Int = 12): List<PlaylistItem> =
    runCatching {
        YouTube.search(query, YouTube.SearchFilter.FILTER_PODCAST).getOrNull()
          ?.items?.filterIsInstance<PlaylistItem>().orEmpty().take(limit)
      }
      .getOrDefault(emptyList())

  /** Spotify's show suggestions for [query], matched to YouTube Music shows so they can play. */
  private suspend fun spotifyShows(query: String, limit: Int = 10): List<PlaylistItem> =
    runCatching {
        com.aria.music.spotify.Spotify.searchShows(query, limit).take(limit).map { (name, publisher) ->
          viewModelScope.async(Dispatchers.IO) {
            searchShows("$name ${publisher.orEmpty()}".trim(), 5)
              .firstOrNull { it.title.lowercase().contains(name.lowercase().take(12)) }
          }
        }.awaitAll().filterNotNull()
      }
      .getOrDefault(emptyList())

  fun loadGenre(name: String) {
    if (genreShows.value.containsKey(name)) return
    viewModelScope.launch(Dispatchers.IO) {
      val yt = searchShows("$name podcasts", 20)
      val sp = spotifyShows("$name podcasts", 10)
      val mixed = buildList {
        for (i in 0 until maxOf(yt.size, sp.size)) {
          yt.getOrNull(i)?.let { add(it) }
          sp.getOrNull(i)?.let { add(it) }
        }
      }.distinctBy { it.id }
      genreShows.update { it + (name to mixed) }
    }
  }

  /**
   * Builds the Podcasts tab's own suggestions. Shows come from YouTube's podcast shelves when they
   * load, and always from searching YouTube Music and Spotify, so the rows never depend on one feed.
   * Episodes are the latest ones of those shows. Music is never mixed in.
   */
  private suspend fun deriveSuggestions() = suggestMutex.withLock {
    val sections = if (sectionsArePodcast) exploreSections.value else emptyList()
    val mine = followed.first()
    val followedKeys = mine.mapNotNull { showKey(it.playlist.browseId) }.toSet()
    val progressShows =
      PodcastProgress.entries.value.values.mapNotNull { it.showBrowseId }.map { showKey(it) }.toSet()
    val key = sections.isNotEmpty().toString() + followedKeys.sorted().joinToString()
    if (key == suggestionsFor) return@withLock
    suggestionsFor = key

    fun isTop(title: String) =
      title.lowercase().let { "top" in it || "popular" in it || "trending" in it || "chart" in it }
    val shelfShows =
      sections
        .flatMap { sec -> sec.items.filterIsInstance<PlaylistItem>().map { sec.title to it } }
    val shelfTop = shelfShows.filter { (t, _) -> isTop(t) }.map { it.second }.ifEmpty { shelfShows.map { it.second } }

    // Charts and recommendations are independent, so all of their lookups run at the same time
    // (they used to run one after another, which is what made the tab slow to fill).
    val names =
      (mine.map { it.playlist.name } + PodcastProgress.entries.value.values.mapNotNull { it.show })
        .distinct().shuffled().take(5)
    val (searched, spTop, likeYt, likeSp) = coroutineScope {
      val s1 =
        async {
          coroutineScope {
            listOf("top podcasts", "popular podcasts", "trending podcasts")
              .map { q -> async(Dispatchers.IO) { searchShows(q, 15) } }
              .awaitAll()
              .flatten()
          }
        }
      val s2 = async { spotifyShows("top podcasts", 12) }
      val s3 =
        async {
          coroutineScope { names.map { n -> async(Dispatchers.IO) { searchShows(n, 6) } }.awaitAll().flatten() }
        }
      val s4 = async { coroutineScope { names.take(2).map { n -> async { spotifyShows(n, 6) } }.awaitAll().flatten() } }
      listOf(s1.await(), s2.await(), s3.await(), s4.await())
    }
    topShows.value =
      (shelfTop + searched + spTop).distinctBy { it.id }.filter { showKey(it.id) !in followedKeys }

    val rec =
      buildList {
          for (i in 0 until maxOf(likeYt.size, likeSp.size)) {
            likeYt.getOrNull(i)?.let { add(it) }
            likeSp.getOrNull(i)?.let { add(it) }
          }
        }
        .distinctBy { it.id }
        .filter { showKey(it.id) !in followedKeys }
    // With nothing followed yet, recommend from the genres instead.
    val fallback =
      if (rec.size >= 6) emptyList()
      else coroutineScope {
        listOf("business", "comedy", "technology", "news", "true crime")
          .map { g -> async(Dispatchers.IO) { searchShows("$g podcasts", 4) } }
          .awaitAll().flatten()
      }
    val topIds = topShows.value.take(10).map { it.id }.toSet()
    recShows.value =
      (rec + fallback).distinctBy { it.id }.filter { showKey(it.id) !in followedKeys && it.id !in topIds }

    // Episodes: the latest of the top and recommended shows (and shelf episodes, when they exist).
    suspend fun latestOf(shows: List<PlaylistItem>, per: Int): List<SongItem> = coroutineScope {
      shows.take(8).map { sh ->
        async(Dispatchers.IO) {
          runCatching { YouTube.podcast(sh.id.removePrefix("VL")).getOrNull()?.songs?.take(per) }.getOrNull().orEmpty()
        }
      }.awaitAll().flatten()
    }
    val shelfEpisodes =
      sections.flatMap { it.items.filterIsInstance<SongItem>() }.filter { it.isPodcastEpisode }
    val (topEps, recEps0) = coroutineScope {
      val t = async { latestOf(topShows.value, 2) }
      val r = async { latestOf(recShows.value, 2) }
      t.await() to r.await()
    }
    topEpisodes.value = (shelfEpisodes + topEps).distinctBy { it.id }
    val recEps = recEps0.distinctBy { it.id }
    recEpisodes.value =
      recEps.sortedByDescending {
        if (showKey(it.artists.firstOrNull { a -> a.id?.startsWith("MPSP") == true }?.id) in progressShows) 1 else 0
      }
    loadFailed.value = topShows.value.isEmpty() && recShows.value.isEmpty() && mine.isEmpty()
  }

  val isLoading = MutableStateFlow(false)
  val isRefreshing = MutableStateFlow(false)
  val isLoadingMore = MutableStateFlow(false)
  private var continuation: String? = null
  private var hasLoadedAll = false

  fun loadPodcastSections() {
    viewModelScope.launch(Dispatchers.IO) {
      if (exploreSections.value.isNotEmpty()) return@launch
      isLoading.value = true
      try {
        val homeRes = YouTube.home().getOrNull()
        val chip = homeRes?.chips?.firstOrNull { it.title.contains("podcast", ignoreCase = true) }
        val browseId = chip?.endpoint?.browseId ?: "FEmusic_home"
        val params = chip?.endpoint?.params
        sectionsArePodcast = chip != null
        val sectionsRes = YouTube.home(browseId = browseId, params = params).getOrNull()
        continuation = sectionsRes?.continuation
        val sections =
          sectionsRes?.sections?.mapNotNull { section ->
            val filtered =
              section.items.filter {
                (it is SongItem && it.isPodcastEpisode) ||
                  (it is PlaylistItem && it.isPodcast) ||
                  (it is PlaylistItem)
              }
            filtered.takeIf { it.isNotEmpty() }?.let { section.copy(items = it) }
          } ?: emptyList()
        exploreSections.value = sections
        loadFailed.value = false
        viewModelScope.launch(Dispatchers.IO) { runCatching { deriveSuggestions() } }
      } catch (e: Exception) {
        reportException(e)
      } finally {
        isLoading.value = false
      }
    }
  }

  fun loadMorePodcastSections() {
    val cont = continuation ?: return
    if (isLoadingMore.value || hasLoadedAll) return
    viewModelScope.launch(Dispatchers.IO) {
      isLoadingMore.value = true
      try {
        var currentContinuation: String? = cont
        var pagesLoaded = 0
        // Three pages are plenty for suggestions; loading the whole feed made the tab lag.
        while (currentContinuation != null && pagesLoaded++ < 3) {
          val nextHome = YouTube.home(currentContinuation).getOrNull() ?: break
          currentContinuation = nextHome.continuation
          continuation = currentContinuation

          val newSections =
            nextHome.sections.mapNotNull { section ->
              val filtered =
                section.items.filter {
                  (it is SongItem && it.isPodcastEpisode) ||
                    (it is PlaylistItem && it.isPodcast) ||
                    (it is PlaylistItem)
                }
              filtered.takeIf { it.isNotEmpty() }?.let { section.copy(items = it) }
            }

          if (newSections.isNotEmpty()) {
            exploreSections.update { current ->
              val existingTitles = current.map { it.title }.toSet()
              current + newSections.filter { it.title !in existingTitles }
            }
            viewModelScope.launch(Dispatchers.IO) { runCatching { deriveSuggestions() } }
          }
        }
        hasLoadedAll = true
      } catch (e: Exception) {
        reportException(e)
      } finally {
        isLoadingMore.value = false
      }
    }
  }

  fun refresh() {
    viewModelScope.launch(Dispatchers.IO) {
      isRefreshing.value = true
      try {
        loadNewEpisodes()
        continuation = null
        hasLoadedAll = false
        val homeRes = YouTube.home().getOrNull()
        val chip = homeRes?.chips?.firstOrNull { it.title.contains("podcast", ignoreCase = true) }
        val browseId = chip?.endpoint?.browseId ?: "FEmusic_home"
        val params = chip?.endpoint?.params
        sectionsArePodcast = chip != null
        val sectionsRes = YouTube.home(browseId = browseId, params = params).getOrNull()
        continuation = sectionsRes?.continuation
        val sections =
          sectionsRes?.sections?.mapNotNull { section ->
            val filtered =
              section.items.filter {
                (it is SongItem && it.isPodcastEpisode) ||
                  (it is PlaylistItem && it.isPodcast) ||
                  (it is PlaylistItem)
              }
            filtered.takeIf { it.isNotEmpty() }?.let { section.copy(items = it) }
          } ?: emptyList()
        exploreSections.value = sections
        loadFailed.value = false
        viewModelScope.launch(Dispatchers.IO) { runCatching { deriveSuggestions() } }
      } catch (e: Exception) {
        reportException(e)
      } finally {
        isRefreshing.value = false
      }
    }
  }

  /** Latest episodes of the first [MAX_SHOWS] followed shows, newest first. */
  val newEpisodes = MutableStateFlow<List<SongItem>>(emptyList())
  private var newEpisodesFor: Set<String>? = null
  private var newEpisodesAtMs = 0L

  fun loadNewEpisodes() {
    viewModelScope.launch(Dispatchers.IO) {
      val showIds = followed.first().mapNotNull { it.playlist.browseId }.toSet()
      val now = System.currentTimeMillis()
      if (showIds == newEpisodesFor && now - newEpisodesAtMs < NEW_EPISODES_TTL_MS) return@launch
      val results =
        showIds
          .take(MAX_SHOWS)
          .map { id -> async { YouTube.podcast(id).getOrNull()?.songs?.take(PER_SHOW) } }
          .awaitAll()
      // Offline: keep the list for the same shows, and retry next time.
      if (showIds.isNotEmpty() && results.all { it == null } && showIds == newEpisodesFor) {
        return@launch
      }
      newEpisodes.value =
        results
          .filterNotNull()
          .flatten()
          .sortedByDescending { EpisodeDates.parse(it.publishedText, now) ?: 0L }
          .take(MAX_EPISODES)
      if (results.none { it == null }) {
        newEpisodesFor = showIds
        newEpisodesAtMs = now
      }
    }
  }

  private companion object {
    const val MAX_SHOWS = 20
    const val PER_SHOW = 5
    const val MAX_EPISODES = 20
    const val NEW_EPISODES_TTL_MS = 30 * 60 * 1000L
  }
}

@HiltViewModel
class ArtistSongsViewModel
@Inject
constructor(
  @ApplicationContext context: Context,
  database: MusicDatabase,
  savedStateHandle: SavedStateHandle,
) : ViewModel() {
  private val artistId = savedStateHandle.get<String>("artistId")!!
  val artist = database.artist(artistId).stateIn(viewModelScope, SharingStarted.Lazily, null)

  val songs =
    context.dataStore.data
      .map {
        Triple(
          (try {
              it[ArtistSongSortTypeKey]
            } catch (e: Exception) {
              null
            })
            .toEnum(ArtistSongSortType.CREATE_DATE) to
            ((try {
              it[ArtistSongSortDescendingKey]
            } catch (e: Exception) {
              null
            }) ?: true),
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
        )
      }
      .distinctUntilChanged()
      .flatMapLatest { (sortDesc, hideExplicit, hideVideoSongs) ->
        val (sortType, descending) = sortDesc
        database.artistSongs(artistId, sortType, descending).map {
          it.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs)
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
}

@HiltViewModel
class LibraryMixViewModel
@Inject
constructor(
  @ApplicationContext context: Context,
  database: MusicDatabase,
  private val syncUtils: SyncUtils,
) : ViewModel() {
  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing = _isRefreshing.asStateFlow()

  val syncAllLibrary = { viewModelScope.launch(Dispatchers.IO) { syncUtils.tryAutoSync() } }

  fun refresh() {
    viewModelScope.launch(Dispatchers.IO) {
      _isRefreshing.value = true
      syncUtils.performFullSyncSuspend()
      _isRefreshing.value = false
    }
  }

  val topValue =
    context.dataStore.data
      .map {
        (try {
          it[TopSize]
        } catch (e: Exception) {
          null
        }) ?: "50"
      }
      .distinctUntilChanged()
  var artists =
    database
      .artistsBookmarked(
        ArtistSortType.CREATE_DATE,
        true,
      )
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
  var albums =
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
        database.albumsLiked(AlbumSortType.CREATE_DATE, true).map {
          it.filterExplicitAlbums(hideExplicit)
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
  var playlists =
    context.dataStore.data
      .map {
        (try {
          it[HideYoutubeShortsKey]
        } catch (e: Exception) {
          null
        }) ?: false
      }
      .distinctUntilChanged()
      .flatMapLatest { hideYoutubeShorts ->
        database.playlists(PlaylistSortType.CREATE_DATE, true).map {
          it.filterYoutubeShorts(hideYoutubeShorts)
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  init {
    viewModelScope.launch(Dispatchers.IO) {
      albums.collect { albums ->
        albums
          .filter {
            !it.album.isLocal && !it.id.startsWith("LOCAL_ALBUM_") && it.album.songCount == 0
          }
          .forEach { album ->
            YouTube.album(album.id)
              .onSuccess { albumPage ->
                database.query { update(album.album, albumPage, album.artists) }
              }
              .onFailure {
                reportException(it)
                if (it.message?.contains("NOT_FOUND") == true) {
                  database.query { delete(album.album) }
                }
              }
          }
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      artists.collect { artists ->
        artists
          .map { it.artist }
          .filter {
            !it.isLocal &&
              !it.id.startsWith("LOCAL_ARTIST_") &&
              (it.thumbnailUrl == null ||
                Duration.between(
                  it.lastUpdateTime,
                  LocalDateTime.now(),
                ) > Duration.ofDays(10))
          }
          .forEach { artist ->
            YouTube.artist(artist.id).onSuccess { artistPage ->
              database.query { update(artist, artistPage) }
            }
          }
      }
    }
  }
}

@HiltViewModel
class LibraryViewModel @Inject constructor() : ViewModel() {
  private val curScreen = mutableStateOf(LibraryFilter.LIBRARY)
  val filter: MutableState<LibraryFilter> = curScreen
}
