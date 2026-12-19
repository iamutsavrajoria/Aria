package com.aria.music.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aria.app.spotify.SpotifyPlaybackResolver
import com.aria.app.spotify.SpotifyQueue
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.aria.music.db.MusicDatabase
import com.aria.music.models.toMediaMetadata
import com.aria.music.spotify.Spotify
import com.aria.music.spotify.SpotifyProfileCache
import com.aria.music.spotify.SpotifyRecommendationEngine
import com.aria.music.spotify.models.SpotifyHomeFeedItem
import com.aria.music.spotify.models.SpotifyTrack
import com.aria.music.spotifyimport.SpotifyImportRepository
import com.aria.music.utils.reportException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One tile in a Spotify home row. */
sealed interface SpotifyHomeTile {
  val key: String
  val title: String
  val subtitle: String?
  val imageUrl: String?

  data class Track(val track: SpotifyTrack) : SpotifyHomeTile {
    override val key = "t_" + track.id
    override val title = track.name
    override val subtitle = track.artists.joinToString { it.name }
    override val imageUrl = track.album?.images?.firstOrNull()?.url
  }

  data class Playlist(
    val id: String,
    override val title: String,
    override val subtitle: String?,
    override val imageUrl: String?,
  ) : SpotifyHomeTile {
    override val key = "p_$id"
  }

  data class Album(
    val id: String,
    override val title: String,
    val artistName: String,
    override val imageUrl: String?,
  ) : SpotifyHomeTile {
    override val key = "al_$id"
    override val subtitle = artistName
  }

  data class Artist(
    val id: String,
    override val title: String,
    override val imageUrl: String?,
  ) : SpotifyHomeTile {
    override val key = "ar_$id"
    override val subtitle: String? = null
  }
}

/** A row of tiles on Home. [kind] decides where it is placed and how it looks. */
data class SpotifyHomeRow(
  val key: String,
  val title: String,
  val kind: Kind,
  val tiles: List<SpotifyHomeTile>,
) {
  enum class Kind { FEED, RECOMMENDED, TOP_TRACKS, TOP_ARTISTS, PLAYLISTS, NEW_RELEASES }

  val tracks: List<SpotifyTrack>
    get() = tiles.filterIsInstance<SpotifyHomeTile.Track>().map { it.track }
}

/**
 * Spotify-powered Home rows:
 * - Spotify's own personalized home feed (Daily Mix, Discover Weekly, Release Radar, ...)
 * - "Recommended for you", built by the recommendation engine ported from Meld
 * - Your top tracks and artists, your Spotify playlists, and new releases from artists you like.
 *
 * Songs are played from YouTube Music through [SpotifyPlaybackResolver]; Spotify only supplies
 * the taste data, so no Premium account is needed.
 */
@HiltViewModel
class SpotifyHomeViewModel
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val database: MusicDatabase,
  private val spotifyImportRepository: SpotifyImportRepository,
  val resolver: SpotifyPlaybackResolver,
) : ViewModel() {

  private val _rows = MutableStateFlow<List<SpotifyHomeRow>>(emptyList())
  val rows: StateFlow<List<SpotifyHomeRow>> = _rows.asStateFlow()

  /** null until the session has been checked. */
  private val _isLoggedIn = MutableStateFlow<Boolean?>(null)
  val isLoggedIn: StateFlow<Boolean?> = _isLoggedIn.asStateFlow()

  private val _isLoading = MutableStateFlow(false)
  val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

  /** Track id currently being matched to YouTube Music, to show a spinner. */
  private val _resolvingId = MutableStateFlow<String?>(null)
  val resolvingId: StateFlow<String?> = _resolvingId.asStateFlow()

  private val loadMutex = Mutex()

  /** Playlists found by searching Spotify for your artists: Spotify's own and other people's. */
  private val _searchedPlaylists = MutableStateFlow<List<SpotifyHomeTile.Playlist>>(emptyList())
  val searchedPlaylists: StateFlow<List<SpotifyHomeTile.Playlist>> = _searchedPlaylists.asStateFlow()
  private var searchedFor: List<String> = emptyList()

  fun searchPlaylists(names: List<String>) {
    if (names.isEmpty() || names == searchedFor) return
    searchedFor = names
    viewModelScope.launch(Dispatchers.IO) {
      // Wait for Home's own rows to finish loading first.
      kotlinx.coroutines.delay(3_000)
      val found =
        coroutineScope {
          names.map { name ->
            async {
              runCatching {
                Spotify.search(name, listOf("playlist"), limit = 12).getOrNull()?.playlists?.items.orEmpty()
              }.getOrDefault(emptyList())
            }
          }.flatMap { it.await() }
        }
      _searchedPlaylists.value =
        found
          .filter { it.id.isNotBlank() && it.name.isNotBlank() }
          .distinctBy { it.id }
          .map { SpotifyHomeTile.Playlist(it.id, it.name, it.owner?.displayName, it.images.firstOrNull()?.url) }
    }
  }

  init {
    load(force = false)
  }

  fun refresh() = load(force = true)

  /** Called when Home comes back on screen: picks up a login finished on another screen. */
  fun recheckLogin() {
    if (_isLoggedIn.value != true) load(force = false)
  }

  private fun load(force: Boolean) {
    viewModelScope.launch(Dispatchers.IO) {
      if (loadMutex.isLocked) return@launch
      loadMutex.withLock {
        _isLoading.value = true
        try {
          val session = runCatching { spotifyImportRepository.restoreSession() }.getOrNull()
          val loggedIn = session?.isAuthenticated == true
          _isLoggedIn.value = loggedIn
          if (!loggedIn) {
            _rows.value = emptyList()
            return@withLock
          }
          if (force) SpotifyProfileCache.forceRefresh(context, database)
          _rows.value = buildRows { partial -> _rows.value = partial }
        } catch (e: Exception) {
          reportException(e)
        } finally {
          _isLoading.value = false
        }
      }
    }
  }

  private suspend fun buildRows(onPartial: (List<SpotifyHomeRow>) -> Unit): List<SpotifyHomeRow> = coroutineScope {
    val feedDeferred = async { Spotify.home(sectionItemsLimit = 40).getOrNull() }
    val topTracksDeferred = async {
      runCatching { SpotifyProfileCache.getTopTracks(context, database, limit = 50) }
        .getOrDefault(emptyList())
    }
    val topArtistsDeferred = async {
      runCatching { SpotifyProfileCache.getTopArtists(context, database, limit = 30) }
        .getOrDefault(emptyList())
    }
    val playlistsDeferred = async {
      // Only playlists you made yourself, not ones you saved from other people or from Spotify.
      val me = Spotify.me().getOrNull()?.displayName
      val all = Spotify.myPlaylists(limit = 30).getOrNull()?.items.orEmpty()
      if (me.isNullOrBlank()) all else all.filter { it.owner?.displayName == me }
    }
    val newReleasesDeferred = async {
      Spotify.newReleases(limit = 50).getOrNull()?.albums?.items.orEmpty()
    }

    // Paint Spotify's own feed and your playlists as soon as they arrive, without waiting for the
    // slower taste data (top tracks, recommendations).
    run {
      val earlyFeed = feedDeferred.await()
      val earlyPlaylists = playlistsDeferred.await()
      val early = buildList {
        if (earlyPlaylists.isNotEmpty()) {
          add(
            SpotifyHomeRow(
              "playlists",
              "Your Spotify playlists",
              SpotifyHomeRow.Kind.PLAYLISTS,
              earlyPlaylists.map {
                SpotifyHomeTile.Playlist(it.id, it.name, it.owner?.displayName, it.images.firstOrNull()?.url)
              },
            ),
          )
        }
        earlyFeed?.sections.orEmpty().forEachIndexed { index, section ->
          val title = section.title?.takeIf { it.isNotBlank() } ?: return@forEachIndexed
          val tiles =
            section.items.mapNotNull { item ->
              when (item) {
                is SpotifyHomeFeedItem.Playlist ->
                  SpotifyHomeTile.Playlist(
                    item.id,
                    item.name,
                    item.description?.stripHtml()?.takeIf { it.isNotBlank() } ?: item.ownerName,
                    item.imageUrl,
                  )
                is SpotifyHomeFeedItem.Album ->
                  SpotifyHomeTile.Album(item.id, item.name, item.artists.joinToString { it.name }, item.imageUrl)
                is SpotifyHomeFeedItem.Artist -> SpotifyHomeTile.Artist(item.id, item.name, item.imageUrl)
              }
            }
          if (tiles.size >= 2) add(SpotifyHomeRow("feed_$index", title, SpotifyHomeRow.Kind.FEED, tiles))
        }
      }
      if (early.isNotEmpty()) onPartial(early)
    }

    val topTracks = topTracksDeferred.await()
    val topArtists = topArtistsDeferred.await()

    // "Recommended for you": seed the engine with a few of your current top tracks and merge.
    val recommendedDeferred = async {
      val known = topTracks.mapTo(HashSet()) { it.id }
      topTracks
        .take(8)
        .shuffled()
        .take(3)
        .map { seed ->
          async {
            runCatching {
                SpotifyRecommendationEngine.getRecommendations(
                  seedTrack = seed,
                  limit = 15,
                  context = context,
                  database = database,
                )
              }
              .getOrDefault(emptyList())
          }
        }
        .flatMap { it.await() }
        .filter { it.id.isNotEmpty() && it.id !in known }
        .distinctBy { it.id }
        .shuffled()
        .take(30)
    }

    val feed = feedDeferred.await()
    val playlists = playlistsDeferred.await()
    val newReleases = newReleasesDeferred.await()
    val recommended = recommendedDeferred.await()

    val feedRows =
      feed
        ?.sections
        .orEmpty()
        .mapIndexedNotNull { index, section ->
          val title = section.title?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
          val tiles =
            section.items.mapNotNull { item ->
              when (item) {
                is SpotifyHomeFeedItem.Playlist ->
                  SpotifyHomeTile.Playlist(
                    id = item.id,
                    title = item.name,
                    subtitle = item.description?.stripHtml()?.takeIf { it.isNotBlank() }
                      ?: item.ownerName,
                    imageUrl = item.imageUrl,
                  )
                is SpotifyHomeFeedItem.Album ->
                  SpotifyHomeTile.Album(
                    id = item.id,
                    title = item.name,
                    artistName = item.artists.joinToString { it.name },
                    imageUrl = item.imageUrl,
                  )
                is SpotifyHomeFeedItem.Artist ->
                  SpotifyHomeTile.Artist(id = item.id, title = item.name, imageUrl = item.imageUrl)
              }
            }
          if (tiles.size < 2) null
          else SpotifyHomeRow("feed_$index", title, SpotifyHomeRow.Kind.FEED, tiles)
        }

    // New releases from artists you listen to first, then the rest.
    val likedArtistIds = topArtists.mapTo(HashSet()) { it.id }
    val likedArtistNames = topArtists.mapTo(HashSet()) { it.name.lowercase() }
    val (fromYourArtists, others) =
      newReleases.partition { album ->
        album.artists.any { it.id in likedArtistIds || it.name.lowercase() in likedArtistNames }
      }
    val releases = (fromYourArtists + others).distinctBy { it.id }.take(20)

    buildList {
      if (recommended.isNotEmpty()) {
        add(
          SpotifyHomeRow(
            "recommended",
            "Recommended for you",
            SpotifyHomeRow.Kind.RECOMMENDED,
            recommended.map { SpotifyHomeTile.Track(it) },
          ),
        )
      }
      if (topArtists.isNotEmpty()) {
        add(
          SpotifyHomeRow(
            "top_artists",
            "Your top artists",
            SpotifyHomeRow.Kind.TOP_ARTISTS,
            topArtists.take(20).map {
              SpotifyHomeTile.Artist(it.id, it.name, it.images.firstOrNull()?.url)
            },
          ),
        )
      }
      if (playlists.isNotEmpty()) {
        add(
          SpotifyHomeRow(
            "playlists",
            "Your Spotify playlists",
            SpotifyHomeRow.Kind.PLAYLISTS,
            playlists.map {
              SpotifyHomeTile.Playlist(
                id = it.id,
                title = it.name,
                subtitle = it.owner?.displayName,
                imageUrl = it.images.firstOrNull()?.url,
              )
            },
          ),
        )
      }
      if (releases.isNotEmpty()) {
        add(
          SpotifyHomeRow(
            "new_releases",
            "New releases",
            SpotifyHomeRow.Kind.NEW_RELEASES,
            releases.map { album ->
              SpotifyHomeTile.Album(
                id = album.id,
                title = album.name,
                artistName = album.artists.joinToString { it.name },
                imageUrl = album.images.firstOrNull()?.url,
              )
            },
          ),
        )
      }
      addAll(feedRows)
    }
  }

  /** Plays [tracks] starting at [startIndex], matched to YouTube Music as they come up. */
  fun playTracks(
    title: String,
    tracks: List<SpotifyTrack>,
    startIndex: Int,
    onQueueReady: (SpotifyQueue) -> Unit,
    onError: () -> Unit,
  ) {
    val track = tracks.getOrNull(startIndex) ?: return
    viewModelScope.launch {
      _resolvingId.value = track.id
      val resolved = withContext(Dispatchers.IO) { resolver.resolveTrack(track) }
      _resolvingId.value = null
      if (resolved == null) {
        onError()
        return@launch
      }
      onQueueReady(
        SpotifyQueue(
          title = title,
          tracks = tracks,
          startIndex = startIndex,
          preloadItem = resolved.toMediaMetadata(),
          resolver = resolver,
        ),
      )
    }
  }

  /** Finds the YouTube Music page for a Spotify artist (by name). */
  fun openArtist(name: String, onFound: (String) -> Unit, onError: () -> Unit) {
    viewModelScope.launch {
      val id =
        withContext(Dispatchers.IO) {
          YouTube.search(name, YouTube.SearchFilter.FILTER_ARTIST)
            .getOrNull()
            ?.items
            ?.filterIsInstance<ArtistItem>()
            ?.let { artists ->
              artists.firstOrNull { it.title.equals(name, ignoreCase = true) }
                ?: artists.firstOrNull()
            }
            ?.id
        }
      if (id != null) onFound(id) else onError()
    }
  }

  /** Finds the YouTube Music page for a Spotify album (by name + artist). */
  fun openAlbum(
    name: String,
    artistName: String,
    onFound: (String) -> Unit,
    onError: () -> Unit,
  ) {
    viewModelScope.launch {
      val id =
        withContext(Dispatchers.IO) {
          YouTube.search("$name $artistName", YouTube.SearchFilter.FILTER_ALBUM)
            .getOrNull()
            ?.items
            ?.filterIsInstance<AlbumItem>()
            ?.let { albums ->
              albums.firstOrNull { it.title.equals(name, ignoreCase = true) }
                ?: albums.firstOrNull()
            }
            ?.browseId
        }
      if (id != null) onFound(id) else onError()
    }
  }
}

private fun String.stripHtml(): String =
  replace(Regex("<[^>]*>"), "").replace("&amp;", "&").replace("&#x27;", "'").trim()
