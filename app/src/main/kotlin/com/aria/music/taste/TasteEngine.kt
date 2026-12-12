package com.aria.music.taste

import android.content.Context
import com.aria.music.db.MusicDatabase
import com.aria.music.db.entities.Song
import com.aria.music.utils.isPodcastEpisode
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Aria's own taste engine. It runs on the phone: nothing about your listening is uploaded.
 *
 * 1. [buildProfile] turns your plays, likes and skips into a score for every song and artist.
 *    Recent plays count more (a play loses half its weight every 3 weeks), a full listen counts
 *    more than a half one, a skip counts against the song, and likes count extra.
 * 2. [gather] picks seed songs and artists from that profile (sampled by score, so each refresh
 *    explores a bit differently) and collects what YouTube Music relates to them.
 * 3. The rank functions turn that pool into rows: related to your seeds, close to artists you
 *    like, never what you skipped, never the same artist more than twice, and a share of
 *    exploration so lists don't loop on one taste.
 */
@Singleton
class TasteEngine
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val database: MusicDatabase,
) {
  data class ArtistTaste(val id: String, val name: String, val thumbnailUrl: String?, val score: Double)

  data class SongTaste(val song: Song, val score: Double)

  data class Profile(
    val songs: List<SongTaste>,
    val artists: List<ArtistTaste>,
    val playedSongIds: Set<String>,
    val playedArtistIds: Set<String>,
    val playedArtistNames: Set<String>,
    val recentSongIds: Set<String>,
    val skippedSongIds: Set<String>,
    val blockedArtistIds: Set<String>,
    val blockedArtistNames: Set<String>,
    val totalPlays: Int,
    val externalArtistNames: List<String>,
  ) {
    val maxArtistScore: Double = artists.maxOfOrNull { it.score }?.coerceAtLeast(0.0001) ?: 1.0
    private val nameScore: Map<String, Double> = artists.associate { it.name.trim().lowercase() to it.score }

    /** 0..1: how much you like an artist, by id or by name. */
    fun affinity(artistId: String?, artistName: String?): Double {
      val s =
        artists.firstOrNull { it.id == artistId }?.score
          ?: nameScore[artistName?.trim()?.lowercase()]
          ?: 0.0
      val ext =
        externalArtistNames.indexOfFirst { it.trim().equals(artistName?.trim(), ignoreCase = true) }
      val extScore = if (ext >= 0) 0.6 * 0.92.pow(ext) else 0.0
      return maxOf(s / maxArtistScore, extScore).coerceIn(0.0, 1.0)
    }
  }

  /** What YouTube Music related to the seeds, with how strongly each seed vouched for it. */
  class Pool {
    val songs = ConcurrentHashMap<String, Pair<SongItem, Double>>()
    val artists = ConcurrentHashMap<String, Pair<ArtistItem, Double>>()
    val playlists = ConcurrentHashMap<String, Pair<PlaylistItem, Double>>()
    val albums = ConcurrentHashMap<String, Pair<AlbumItem, Double>>()

    fun addSong(s: SongItem, w: Double) {
      songs.merge(s.id, s to w) { a, b -> a.first to (a.second + b.second) }
    }

    fun addArtist(a: ArtistItem, w: Double) {
      artists.merge(a.id, a to w) { x, y -> x.first to (x.second + y.second) }
    }

    fun addPlaylist(p: PlaylistItem, w: Double) {
      playlists.merge(p.id, p to w) { x, y -> x.first to (x.second + y.second) }
    }

    fun addAlbum(a: AlbumItem, w: Double) {
      albums.merge(a.id, a to w) { x, y -> x.first to (x.second + y.second) }
    }
  }

  private val prefs = context.getSharedPreferences("aria_taste", Context.MODE_PRIVATE)

  @Volatile var lastProfile: Profile? = null
    private set

  @Volatile private var pool: Pool? = null
  @Volatile private var poolAt = 0L

  init {
    instance = this
    com.aria.music.playback.queues.QueueRanker.rerank = ::rerankForQueue
  }

  /** Artists and songs you have blocked in Settings never come back as suggestions. */
  private val excludedArtists: Set<String>
    get() = prefs.getStringSet("excluded_artists", emptySet()).orEmpty()

  private val excludedSongs: Set<String>
    get() = prefs.getStringSet("excluded_songs", emptySet()).orEmpty()

  private fun nowMs() = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()

  // ---- 1. profile ----

  suspend fun buildProfile(externalArtistNames: List<String> = emptyList()): Profile =
    withContext(Dispatchers.IO) {
        val now = nowMs()
      val events = database.events().first().filterNot { it.song.isPodcastEpisode() }.take(8000)
      val songScore = HashMap<String, Double>()
      val songs = HashMap<String, Song>()
      val plays = HashMap<String, Int>()
      val skips = HashMap<String, Int>()
      val artistScore = HashMap<String, Double>()
      val artistInfo = HashMap<String, Pair<String, String?>>()
      val artistPlays = HashMap<String, Int>()
      val artistSkips = HashMap<String, Int>()
      val recent = HashSet<String>()
      var total = 0

      for (e in events) {
        val ts = e.event.timestamp.toInstant(ZoneOffset.UTC).toEpochMilli()
        val song = e.song
        val ageDays = ((now - ts).coerceAtLeast(0L)) / 86_400_000.0
        val weight = 0.5.pow(ageDays / 21.0)
        val durMs = song.song.duration * 1000L
        val completion = if (durMs > 0) (e.event.playTime.toDouble() / durMs).coerceIn(0.0, 1.0) else 0.6
        val skip = e.event.playTime < 15_000L && (durMs <= 0 || e.event.playTime < durMs * 0.3)
        val contrib = weight * (if (skip) -0.4 else 0.3 + 0.7 * completion)
        total++
        songs[song.id] = song
        songScore.merge(song.id, contrib, Double::plus)
        plays.merge(song.id, 1, Int::plus)
        if (skip) skips.merge(song.id, 1, Int::plus)
        if (ageDays <= 14) recent.add(song.id)
        song.artists.forEach { a ->
          artistInfo[a.id] = a.name to a.thumbnailUrl
          artistScore.merge(a.id, contrib, Double::plus)
          artistPlays.merge(a.id, 1, Int::plus)
          if (skip) artistSkips.merge(a.id, 1, Int::plus)
        }
      }

      // Likes count even without plays.
      database.likedSongsByCreateDateAsc().first().filterNot { it.isPodcastEpisode() }.forEach { s ->
        songs[s.id] = s
        songScore.merge(s.id, 0.8, Double::plus)
        s.artists.forEach { a ->
          artistInfo[a.id] = a.name to a.thumbnailUrl
          artistScore.merge(a.id, 0.4, Double::plus)
        }
      }

      val userArtists = excludedArtists
      val userSongs = excludedSongs
      val skippedSongs =
        plays.filter { (id, n) -> n >= 3 && (skips[id] ?: 0).toDouble() / n >= 0.6 }.keys + userSongs
      val blockedArtists =
        artistPlays
          .filter { (id, n) -> n >= 6 && (artistSkips[id] ?: 0).toDouble() / n >= 0.6 }
          .keys + userArtists

      val artistList =
        artistScore
          .filter { it.value > 0 && it.key !in blockedArtists }
          .map { (id, s) ->
            val info = artistInfo[id]
            ArtistTaste(id, info?.first.orEmpty(), info?.second, s)
          }
          .sortedByDescending { it.score }
      val songList =
        songScore
          .filter { it.value > 0 && it.key !in skippedSongs }
          .mapNotNull { (id, s) -> songs[id]?.let { SongTaste(it, s) } }
          .sortedByDescending { it.score }

      val profile =
        Profile(
          songs = songList,
          artists = artistList,
          playedSongIds = plays.keys.toSet(),
          playedArtistIds = artistPlays.keys.toSet(),
          playedArtistNames = artistPlays.keys.mapNotNull { artistInfo[it]?.first?.lowercase() }.toSet(),
          recentSongIds = recent,
          skippedSongIds = skippedSongs.toSet(),
          blockedArtistIds = blockedArtists.toSet(),
          blockedArtistNames = blockedArtists.mapNotNull { artistInfo[it]?.first?.lowercase() }.toSet(),
          totalPlays = total,
          externalArtistNames = externalArtistNames,
        )
      lastProfile = profile
      profile
    }

  // ---- 2. candidates ----

  private fun <T> sampleWeighted(items: List<T>, weight: (T) -> Double, n: Int): List<T> {
    if (items.size <= n) return items
    val rnd = Random(System.nanoTime())
    val left = items.toMutableList()
    val out = ArrayList<T>()
    while (out.size < n && left.isNotEmpty()) {
      val total = left.sumOf { weight(it).coerceAtLeast(0.01) }
      var pick = rnd.nextDouble() * total
      val idx = left.indexOfFirst {
        pick -= weight(it).coerceAtLeast(0.01)
        pick <= 0
      }.let { if (it < 0) left.lastIndex else it }
      out.add(left.removeAt(idx))
    }
    return out
  }

  /** Collects related songs, artists, playlists and albums for a sample of your taste. */
  suspend fun gather(profile: Profile, force: Boolean = false): Pool {
    val cached = pool
    if (!force && cached != null && System.currentTimeMillis() - poolAt < 24L * 3_600_000L) return cached
    val fresh = Pool()
    withContext(Dispatchers.IO) {
      coroutineScope {
        val maxSong = profile.songs.firstOrNull()?.score ?: 1.0
        val seedSongs = sampleWeighted(profile.songs.take(40), { it.score }, 8)
        val seedArtists =
          sampleWeighted(profile.artists.filter { it.id.startsWith("UC") }.take(30), { it.score }, 10)
        val jobs = ArrayList<kotlinx.coroutines.Deferred<Any?>>()
        seedSongs.forEach { seed ->
          jobs += async {
            val w = (seed.score / maxSong).coerceIn(0.2, 1.0)
            val endpoint =
              YouTube.next(WatchEndpoint(videoId = seed.song.id)).getOrNull()?.relatedEndpoint
                ?: return@async
            YouTube.related(endpoint).onSuccess { page ->
              page.songs.forEach { if (it.id != seed.song.id) fresh.addSong(it, w) }
              page.artists.forEach { fresh.addArtist(it, w) }
              page.playlists.forEach { fresh.addPlaylist(it, w) }
              page.albums.forEach { fresh.addAlbum(it, w) }
            }
          }
        }
        // With little history, use the artists from your Spotify top list as seeds too.
        val extra =
          sampleWeighted(profile.externalArtistNames, { 1.0 }, if (seedArtists.size < 3) 5 else 3)
        extra.forEach { name ->
          jobs += async {
            val artist =
              YouTube.search(name, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()?.items
                ?.filterIsInstance<ArtistItem>()?.firstOrNull() ?: return@async
            YouTube.artist(artist.id).onSuccess { page -> addArtistPage(fresh, page.sections, 0.7) }
          }
        }
        val maxArtist = profile.maxArtistScore
        seedArtists.forEach { seed ->
          jobs += async {
            val w = (seed.score / maxArtist).coerceIn(0.2, 1.0)
            YouTube.artist(seed.id).onSuccess { page -> addArtistPage(fresh, page.sections, w) }
          }
        }
        // Use whatever arrived within 9 seconds instead of waiting for the slowest request.
        kotlinx.coroutines.withTimeoutOrNull(9_000L) { jobs.forEach { runCatching { it.await() } } }
        jobs.forEach { it.cancel() }
      }
    }
    pool = fresh
    poolAt = System.currentTimeMillis()
    return fresh
  }

  private fun addArtistPage(
    pool: Pool,
    sections: List<com.music.innertube.pages.ArtistSection>,
    w: Double,
  ) {
    sections.forEach { sec ->
      sec.items.forEach { item ->
        when (item) {
          is SongItem -> pool.addSong(item, w * 0.8)
          is ArtistItem -> pool.addArtist(item, w)
          is PlaylistItem -> pool.addPlaylist(item, w * 0.6)
          is AlbumItem -> pool.addAlbum(item, w * 0.6)
        }
      }
    }
  }

  // ---- 3. ranking ----

  private fun blocked(p: Profile, artists: List<com.music.innertube.models.Artist>) =
    artists.any { (it.id != null && it.id in p.blockedArtistIds) || it.name.lowercase() in p.blockedArtistNames }

  private fun songUsable(s: SongItem, p: Profile) =
    !s.isPodcastEpisode &&
      (s.duration ?: 0) <= 600 &&
      s.id !in p.skippedSongIds &&
      !blocked(p, s.artists)

  /** Picks up to [limit] songs, best first, at most [perArtist] per artist. */
  private fun pick(
    scored: List<Pair<SongItem, Double>>,
    limit: Int,
    perArtist: Int = 2,
  ): List<SongItem> {
    val count = HashMap<String, Int>()
    val out = ArrayList<SongItem>()
    for ((s, _) in scored.sortedByDescending { it.second }) {
      val key = s.artists.firstOrNull()?.name?.lowercase() ?: s.id
      if ((count[key] ?: 0) >= perArtist) continue
      count.merge(key, 1, Int::plus)
      out.add(s)
      if (out.size >= limit) break
    }
    return out
  }

  private fun songScore(s: SongItem, w: Double, maxW: Double, p: Profile, rnd: Random): Double {
    val aff = s.artists.maxOfOrNull { p.affinity(it.id, it.name) } ?: 0.0
    return 0.55 * (w / maxW) + 0.25 * aff + 0.20 * rnd.nextDouble()
  }

  /** Recommended Songs: close to what you play, not played in the last 2 weeks. */
  fun recommendedSongs(pool: Pool, p: Profile, exclude: Set<String>, limit: Int): List<SongItem> {
    val rnd = Random(System.nanoTime())
    val maxW = pool.songs.values.maxOfOrNull { it.second }?.coerceAtLeast(0.0001) ?: 1.0
    return pick(
      pool.songs.values
        .filter { (s, _) -> s.id !in exclude && s.id !in p.recentSongIds && songUsable(s, p) && !s.isVideoSong }
        .map { (s, w) -> s to songScore(s, w, maxW, p, rnd) },
      limit,
    )
  }

  /** Discover New Songs: never played in Aria, from artists near your taste. */
  fun discoverSongs(pool: Pool, p: Profile, exclude: Set<String>, limit: Int): List<SongItem> {
    val perArtist = 3
    val rnd = Random(System.nanoTime())
    val maxW = pool.songs.values.maxOfOrNull { it.second }?.coerceAtLeast(0.0001) ?: 1.0
    return pick(
      pool.songs.values
        .filter { (s, _) ->
          s.id !in exclude && s.id !in p.playedSongIds && songUsable(s, p) && !s.isVideoSong
        }
        .map { (s, w) ->
          // Prefer artists you haven't played: that is what "discover" means.
          val known = s.artists.any { it.name.lowercase() in p.playedArtistNames }
          s to (songScore(s, w, maxW, p, rnd) - (if (known) 0.05 else 0.0))
        },
      limit,
      perArtist,
    )
  }

  /** Discover New Artists: related to your top artists, never played. */
  fun discoverArtists(pool: Pool, p: Profile, limit: Int): List<ArtistItem> {
    val rnd = Random(System.nanoTime())
    val maxW = pool.artists.values.maxOfOrNull { it.second }?.coerceAtLeast(0.0001) ?: 1.0
    return pool.artists.values
      .filter { (a, _) ->
        a.id !in p.playedArtistIds &&
          a.title.lowercase() !in p.playedArtistNames &&
          a.id !in p.blockedArtistIds &&
          a.title.lowercase() !in p.blockedArtistNames
      }
      .sortedByDescending { (_, w) -> 0.8 * (w / maxW) + 0.2 * rnd.nextDouble() }
      .map { it.first }
      .take(limit)
  }

  private fun isSourceMade(p: PlaylistItem): Boolean {
    val a = p.author?.name?.trim()
    return (a.equals("YouTube Music", true) || a.equals("YouTube", true)) &&
      p.id != "LM" && p.id != "SE" && !p.isPodcast &&
      !p.id.startsWith("RDAMVM") && !p.id.startsWith("RDEM") && !p.id.startsWith("RDMM")
  }

  private fun isUserMade(p: PlaylistItem): Boolean {
    val a = p.author?.name?.trim().orEmpty()
    return a.isNotEmpty() && !a.equals("YouTube Music", true) && !a.equals("YouTube", true) &&
      !a.equals("Playlist", true) && !p.isPodcast && p.id != "LM" && p.id != "SE" &&
      !p.id.startsWith("RD") && !p.id.startsWith("OLAK")
  }

  private suspend fun topNames(p: Profile, n: Int): List<String> {
    val local = p.artists.take(12).map { it.name }
    val ext = p.externalArtistNames
    return sampleWeighted((local + ext).distinct(), { 1.0 }, n)
  }

  /** Recommended Playlists: made by YouTube Music itself, picked by your artists. */
  suspend fun recommendedPlaylists(pool: Pool, p: Profile, limit: Int): List<PlaylistItem> {
    val fromPool = pool.playlists.values.filter { isSourceMade(it.first) }.map { it.first to it.second }
    val searched = coroutineScope {
      topNames(p, 6).map { name ->
        async {
          YouTube.search(name, YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST).getOrNull()?.items
            ?.filterIsInstance<PlaylistItem>()?.filter { isSourceMade(it) }.orEmpty()
        }
      }.flatMap { it.await() }.map { it to 0.7 }
    }
    return (fromPool + searched)
      .distinctBy { it.first.id }
      .sortedByDescending { it.second + Random.nextDouble() * 0.3 }
      .map { it.first }
      .take(limit)
  }

  /** Community Playlists: made by people, found through your artists. */
  suspend fun communityPlaylists(pool: Pool, p: Profile, limit: Int): List<PlaylistItem> {
    val fromPool = pool.playlists.values.filter { isUserMade(it.first) }.map { it.first to it.second }
    val searched = coroutineScope {
      topNames(p, 6).map { name ->
        async {
          YouTube.search(name, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).getOrNull()?.items
            ?.filterIsInstance<PlaylistItem>()?.filter { isUserMade(it) }.orEmpty().take(4)
        }
      }.flatMap { it.await() }.map { it to 0.7 }
    }
    return (fromPool + searched)
      .distinctBy { it.first.id }
      .sortedByDescending { it.second + Random.nextDouble() * 0.3 }
      .map { it.first }
      .take(limit)
  }

  /** Music Videos: official videos of artists you play, then videos related to your songs. */
  suspend fun musicVideos(pool: Pool, p: Profile, limit: Int): List<SongItem> {
    val rnd = Random(System.nanoTime())
    val fromSearch = coroutineScope {
      topNames(p, 5).map { name ->
        async {
          YouTube.search("$name official music video", YouTube.SearchFilter.FILTER_VIDEO).getOrNull()
            ?.items?.filterIsInstance<SongItem>().orEmpty().take(6)
        }
      }.flatMap { it.await() }
    }
    val scored =
      (fromSearch.map { it to 0.8 } +
          pool.songs.values.filter { it.first.isVideoSong }.map { it.first to it.second })
        .filter { (s, _) ->
          val t = s.title.lowercase()
          songUsable(s, p) && s.isVideoSong && (s.duration ?: 0) in 1..720 &&
            listOf("lyric", "cover", "live", "reaction", "karaoke", "slowed", "reverb", "remix", "8d").none { it in t }
        }
        .distinctBy { it.first.id }
        .map { (s, w) ->
          val aff = s.artists.maxOfOrNull { p.affinity(it.id, it.name) } ?: 0.0
          s to (0.5 * w.coerceAtMost(1.0) + 0.3 * aff + 0.2 * rnd.nextDouble())
        }
    return pick(scored, limit, perArtist = 2)
  }

  /** New Releases: albums by artists you like first, then the rest; songs are their tracks. */
  suspend fun newReleases(p: Profile): Pair<List<SongItem>, List<AlbumItem>> {
    val albums = YouTube.newReleaseAlbums().getOrNull().orEmpty().distinctBy { it.id }
    val ranked =
      albums.sortedByDescending { a ->
        (a.artists.orEmpty().maxOfOrNull { p.affinity(it.id, it.name) } ?: 0.0) + Random.nextDouble() * 0.1
      }.filterNot { a -> a.artists.orEmpty().any { it.name.lowercase() in p.blockedArtistNames } }
    val fromAlbums = coroutineScope {
      ranked.take(20).map { album ->
        async { runCatching { YouTube.album(album.browseId).getOrNull()?.songs.orEmpty().take(3) }.getOrDefault(emptyList()) }
      }.flatMap { it.await() }
    }
    // If the albums gave too few tracks, fill with the newest songs of your artists.
    val extra =
      if (fromAlbums.size >= 20) emptyList()
      else coroutineScope {
        topNames(p, 5).map { name ->
          async {
            runCatching {
              YouTube.search("$name new song", YouTube.SearchFilter.FILTER_SONG).getOrNull()
                ?.items?.filterIsInstance<SongItem>().orEmpty().take(4)
            }.getOrDefault(emptyList())
          }
        }.flatMap { it.await() }
      }
    val songs = (fromAlbums + extra).distinctBy { it.id }.filter { !it.isPodcastEpisode && it.id !in p.skippedSongIds }
    return songs.take(30) to ranked.take(15)
  }

  /**
   * Autoplay: keeps the first 2 songs as YouTube sends them, then re-orders the rest by your
   * taste and drops what you skip or just played.
   */
  fun rerankForQueue(items: List<SongItem>): List<SongItem> {
    val p = lastProfile ?: return items
    if (p.totalPlays < 10 || items.size <= 3) return items
    val rnd = Random(System.nanoTime())
    val head = items.take(2)
    val rest =
      items.drop(2)
        .filter { it.id !in p.skippedSongIds && !blocked(p, it.artists) }
        .map { s ->
          val aff = s.artists.maxOfOrNull { p.affinity(it.id, it.name) } ?: 0.0
          val recentPenalty = if (s.id in p.recentSongIds) 0.25 else 0.0
          s to (0.6 * aff + 0.4 * rnd.nextDouble() - recentPenalty)
        }
        .sortedByDescending { it.second }
        .map { it.first }
    return head + rest
  }

  companion object {
    @Volatile var instance: TasteEngine? = null
      private set
  }
}
