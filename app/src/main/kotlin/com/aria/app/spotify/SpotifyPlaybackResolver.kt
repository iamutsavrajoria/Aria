package com.aria.app.spotify

import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.aria.music.spotify.SpotifyMapper
import com.aria.music.spotify.models.SpotifyTrack
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import timber.log.Timber

private val VERSION_WORDS =
  listOf(
    "live", "cover", "karaoke", "instrumental", "remix", "sped up", "slowed", "reverb", "8d",
    "tribute", "parody", "nightcore", "bass boosted",
  )

@Singleton
open class SpotifyPlaybackResolver @Inject constructor() {
  private val trackCache =
    object : LinkedHashMap<String, SongItem>(1000, 0.75f, true) {
      override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SongItem>?): Boolean =
        size > 1000
    }
  private val resolutionSemaphore = Semaphore(6)

  fun clearCache() {
    synchronized(trackCache) {
      trackCache.clear()
    }
  }

  open suspend fun resolveTrack(
    track: SpotifyTrack,
    hideExplicit: Boolean = false,
  ): SongItem? =
    try {
      val fastCached = getCached(track.id)
      if (fastCached != null) {
        return fastCached
      }

      resolutionSemaphore.withPermit {
        if (track.id.isNotBlank()) {
          val cachedSong = synchronized(trackCache) { trackCache[track.id] }
          if (cachedSong != null) {
            return@withPermit cachedSong
          }
        }

        val stored = SpotifyMatchStore.manual(track.id) ?: SpotifyMatchStore.auto(track.id)
        val fromStore =
          stored?.let { YouTube.queue(listOf(it)).getOrNull()?.firstOrNull { s -> s.id == it } }
        val resolved = fromStore ?: findBestMatch(track, hideExplicit)
        if (resolved != null && track.id.isNotBlank()) {
          synchronized(trackCache) { trackCache[track.id] = resolved }
          if (fromStore == null) SpotifyMatchStore.saveAuto(track.id, resolved.id)
        }
        resolved
      }
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (e: Exception) {
      Timber.tag("SpotifyResolver").w(e, "Error resolving track: ${track.name}")
      null
    }

  /** User-chosen match; replaces any automatic one and is never overwritten by it. */
  fun setManualMatch(spotifyId: String, song: SongItem) {
    SpotifyMatchStore.saveManual(spotifyId, song.id)
    synchronized(trackCache) { trackCache[spotifyId] = song }
  }

  fun clearMatch(spotifyId: String) {
    SpotifyMatchStore.clear(spotifyId)
    synchronized(trackCache) { trackCache.remove(spotifyId) }
  }

  open fun getCached(trackId: String): SongItem? = synchronized(trackCache) { trackCache[trackId] }

  private suspend fun findBestMatch(
    track: SpotifyTrack,
    hideExplicit: Boolean,
  ): SongItem? {
    val artistNames = track.artists.joinToString(" ") { it.name }.trim()
    val firstArtist = track.artists.firstOrNull()?.name.orEmpty().trim()

    // Search queries in order of preference:
    // 1. "Artist Title" (e.g. "Sachin-Jigar Saibo")
    // 2. "Title Artist" (e.g. "Saibo Sachin-Jigar")
    // 3. "Title" (fallback)
    val queries = buildList {
      val q1 = SpotifyMapper.buildSearchQuery(track).trim()
      if (q1.isNotBlank()) add(q1)
      val q2 = "${track.name} $firstArtist".trim()
      if (q2.isNotBlank() && q2 != q1) add(q2)
      if (track.name.isNotBlank() && track.name != q1 && track.name != q2) {
        add(track.name.trim())
      }
    }
      .distinct()

    var bestSong: SongItem? = null
    var bestScore = 0.0
    // Songs whose titles are written differently on each service (e.g. Devanagari vs romanised)
    // still match when the artist and the length agree.
    var relaxedSong: SongItem? = null

    for (query in queries) {
      // First try anonymous search (setLogin = false) so personal watch history/trending does not
      // hijack the result
      var searchResult =
        YouTube.search(query, YouTube.SearchFilter.FILTER_SONG, setLogin = false).getOrNull()
      var candidates =
        searchResult
          ?.items
          ?.filterIsInstance<SongItem>()
          ?.filter {
            !hideExplicit || !it.explicit
          }
          .orEmpty()

      // If anonymous search returned nothing, fallback to default search
      if (candidates.isEmpty()) {
        searchResult =
          YouTube.search(query, YouTube.SearchFilter.FILTER_SONG, setLogin = null).getOrNull()
        candidates =
          searchResult
            ?.items
            ?.filterIsInstance<SongItem>()
            ?.filter {
              !hideExplicit || !it.explicit
            }
            .orEmpty()
      }

      for (candidate in candidates) {
        val titleSim = SpotifyMapper.titleSimilarity(track.name, candidate.title)
        // Filter out candidates whose titles do not resemble the track name (e.g. "Saibo" vs
        // "Sajna")
        val candidateArtists = candidate.artists.joinToString(" ") { it.name }.lowercase()
        val artistMatch =
          track.artists.any { a ->
            a.name.isNotBlank() && candidateArtists.contains(a.name.trim().lowercase())
          }
        val durationClose =
          track.durationMs > 0 &&
            candidate.duration?.let { abs(it - track.durationMs / 1000) <= 5 } == true
        if (titleSim < 0.25) {
          if (artistMatch && durationClose && relaxedSong == null) relaxedSong = candidate
          continue
        }
        // Same title, different artist is the classic wrong pick (many songs share a name).
        // Only accept it as a last resort when the title is identical and the length agrees.
        if (!artistMatch && track.artists.any { it.name.isNotBlank() }) {
          if (titleSim >= 0.9 && durationClose && relaxedSong == null) relaxedSong = candidate
          continue
        }
        // Skip alternate versions (live, cover, remix, slowed...) unless the track itself is one.
        val wantedTitle = track.name.lowercase()
        val candidateTitle = candidate.title.lowercase()
        if (
          VERSION_WORDS.any { w ->
            val re = Regex("\\b" + Regex.escape(w) + "\\b")
            re.containsMatchIn(candidateTitle) && !re.containsMatchIn(wantedTitle)
          }
        ) {
          continue
        }

        val score =
          SpotifyMapper.matchScore(
            spotifyTitle = track.name,
            spotifyArtist = artistNames,
            spotifyDurationMs = track.durationMs,
            candidateTitle = candidate.title,
            candidateArtist = candidate.artists.joinToString(" ") { it.name },
            candidateDurationSec = candidate.duration,
          )

        if (score > bestScore) {
          bestScore = score
          bestSong = candidate
        }

        // If high confidence match found (>= 0.85), return immediately
        if (bestScore >= 0.85) {
          return bestSong
        }
      }

      // If good match found (>= 0.55), don't query further
      if (bestScore >= 0.55) {
        return bestSong
      }
    }

    // Return best match only if confidence score is acceptable (>= 0.35)
    return if (bestScore >= 0.35) bestSong else relaxedSong
  }

  open suspend fun resolveTracks(
    tracks: List<SpotifyTrack>,
    hideExplicit: Boolean = false,
  ): Map<String, SongItem> = coroutineScope {
    val uniqueTracks = tracks.distinctBy { it.id }
    val resultMap = ConcurrentHashMap<String, SongItem>()

    uniqueTracks
      .map { track ->
        async {
          val resolved = resolveTrack(track, hideExplicit)
          if (resolved != null) {
            resultMap[track.id] = resolved
          }
        }
      }
      .awaitAll()

    resultMap
  }

  open suspend fun resolveAndFilter(
    tracks: List<SpotifyTrack>,
    hideExplicit: Boolean,
  ): List<SongItem> {
    val map = resolveTracks(tracks, hideExplicit)
    return tracks.filter { !hideExplicit || !it.explicit }.mapNotNull { map[it.id] }
  }

  open fun findBestMatch(
    candidates: List<SongItem>,
    track: SpotifyTrack,
    hideExplicit: Boolean = false,
  ): SongItem? {
    val allowed = candidates.filter { !hideExplicit || !it.explicit }
    if (allowed.isEmpty()) return null

    val trackNameLower = track.name.trim().lowercase()
    val trackArtistsLower =
      track.artists.map { it.name.trim().lowercase() }.filter { it.isNotBlank() }
    val targetDurationSec = if (track.durationMs > 0) track.durationMs / 1000 else null

    var bestCandidate: SongItem? = null
    var highestScore = Int.MIN_VALUE

    for (candidate in allowed) {
      var score = 0
      val candidateTitleLower = candidate.title.trim().lowercase()
      val candidateArtistsLower = candidate.artists.map { it.name.trim().lowercase() }

      // 1. Title match
      if (candidateTitleLower == trackNameLower) {
        score += 30
      } else if (
        candidateTitleLower.contains(trackNameLower) || trackNameLower.contains(candidateTitleLower)
      ) {
        score += 15
      }

      // 2. Artist match
      val hasArtistMatch = trackArtistsLower.any { spArtist ->
        candidateArtistsLower.any { ytArtist ->
          ytArtist == spArtist || ytArtist.contains(spArtist) || spArtist.contains(ytArtist)
        }
      }
      if (hasArtistMatch) {
        score += 25
      }

      // 3. Duration match (if available)
      val candidateDuration = candidate.duration
      if (targetDurationSec != null && candidateDuration != null && candidateDuration > 0) {
        val diffSec = abs(candidateDuration - targetDurationSec)
        when {
          diffSec <= 3 -> score += 20
          diffSec <= 8 -> score += 12
          diffSec <= 20 -> score += 5
          diffSec > 60 -> score -= 25 // strong penalty for extended mixes / snippets
        }
      }

      // 4. Penalties for unwanted versions if original track doesn't specify them
      val unwantedKeywords = listOf("karaoke", "instrumental", "cover", "tribute", "parody")
      for (keyword in unwantedKeywords) {
        if (!trackNameLower.contains(keyword) && candidateTitleLower.contains(keyword)) {
          score -= 30
        }
      }
      if (!trackNameLower.contains("live") && candidateTitleLower.contains("live")) {
        score -= 15
      }

      if (score > highestScore) {
        highestScore = score
        bestCandidate = candidate
      }
    }

    return if (highestScore > 0) bestCandidate else allowed.firstOrNull()
  }
}
