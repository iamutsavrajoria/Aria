package com.aria.music.ui.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.aria.music.LocalPlayerConnection
import com.aria.music.extensions.toMediaItem
import com.aria.music.models.toMediaMetadata
import com.aria.music.playback.queues.ListQueue
import com.aria.music.ui.component.toSongItem
import com.aria.music.utils.EpisodeDates
import com.aria.music.utils.EpisodeProgress
import com.aria.music.utils.PodcastProgress
import com.aria.music.viewmodels.PodcastsViewModel

/** Row ids of the Podcasts tab, in order. Genres are drawn by the tab itself. */
val PodcastRowIds =
  listOf("pod_keep", "pod_shows", "pod_latest", "pod_top_eps", "pod_rec_eps", "pod_rec_shows", "pod_top_shows")

/** Podcast genres: id used in the page route, name shown, and the tile colour. */
val PodcastGenres =
  listOf(
    Triple("business", "Business", 0xFFB8862B), Triple("comedy", "Comedy", 0xFF8A8A2E),
    Triple("true_crime", "True Crime", 0xFF9A3F44), Triple("health", "Health", 0xFF2E7D4F),
    Triple("technology", "Technology", 0xFF2B6F8F), Triple("education", "Education", 0xFF2A7C86),
    Triple("news", "News", 0xFF5C4DB8), Triple("sports", "Sports", 0xFFB5532B),
    Triple("stories", "Stories", 0xFF6B3A8F), Triple("music", "Music", 0xFF3F3F9A),
    Triple("society", "Society", 0xFF8A5A2B), Triple("film_tv", "Film and TV", 0xFF7A2B5A),
  )

private fun fmtDuration(seconds: Int?): String? =
  seconds?.takeIf { it > 0 }?.let {
    val h = it / 3600
    val m = (it % 3600) / 60
    if (h > 0) "${h}h ${m}m" else "${m} min"
  }

private fun dayGroup(text: String?): String {
  val at = EpisodeDates.parse(text) ?: return "Earlier"
  val days = (System.currentTimeMillis() - at) / 86_400_000L
  return when {
    days < 1 -> "Today"
    days < 2 -> "Yesterday"
    days < 7 -> "This week"
    else -> "Earlier"
  }
}

private fun SongItem.isPlayed(): Boolean =
  (PodcastProgress.get(id)?.finished == true) || (playedPercent ?: 0) >= PodcastProgress.REMOTE_PLAYED_PERCENT

/** The Podcasts tab's rows, built the same way as the Home rows so they share their look. */
@Composable
fun rememberPodcastRows(
  navController: NavController,
  snackbarHostState: SnackbarHostState,
  viewModel: PodcastsViewModel,
  unplayedOnly: Boolean,
  genreRowId: String? = null,
): List<HomeRowData> {
  val playerConnection = LocalPlayerConnection.current
  val followed by viewModel.podcasts.collectAsState()
  val newEpisodes by viewModel.newEpisodes.collectAsState()
  val topEpisodes by viewModel.topEpisodes.collectAsState()
  val recEpisodes by viewModel.recEpisodes.collectAsState()
  val recShows by viewModel.recShows.collectAsState()
  val topShows by viewModel.topShows.collectAsState()
  val genreShows by viewModel.genreShows.collectAsState()
  val progress by PodcastProgress.entries.collectAsState()
  val inProgress = remember(progress) { PodcastProgress.inProgress(progress).take(20) }

  fun episodeEntries(list: List<SongItem>, queueTitle: String, group: Boolean = false): List<HomeEntry> {
    val shown = list.filter { !unplayedOnly || !it.isPlayed() }
    val items = shown.map { it.toMediaMetadata().toMediaItem() }
    return shown.mapIndexed { i, e ->
      HomeEntry(
        key = "ep_${queueTitle}_${e.id}",
        title = e.title,
        subtitle = listOfNotNull(e.artists.firstOrNull()?.name, e.publishedText, fmtDuration(e.duration)).joinToString(" • "),
        imageUrl = e.thumbnail,
        badge = fmtDuration(e.duration),
        group = if (group) dayGroup(e.publishedText) else null,
        onClick = { playerConnection?.playQueue(ListQueue(title = queueTitle, items = items, startIndex = i)) },
      )
    }
  }

  fun showEntry(p: PlaylistItem, rank: Int? = null) =
    HomeEntry(
      key = "show_${p.id}",
      title = p.title,
      subtitle = p.author?.name,
      imageUrl = p.thumbnail,
      badge = rank?.toString(),
      onClick = { navController.navigate("online_playlist/${p.id}") },
    )

  return remember(followed, newEpisodes, topEpisodes, recEpisodes, recShows, topShows, inProgress, unplayedOnly, genreShows, genreRowId) {
    val keepEntries =
      inProgress.map { ep: EpisodeProgress ->
        val song = ep.toSongItem()
        HomeEntry(
          key = "keep_${ep.id}",
          title = ep.title,
          subtitle = listOfNotNull(ep.show, ep.remainingMs?.let { "${it / 60000} min left" }).joinToString(" • "),
          imageUrl = ep.thumbnailUrl,
          onClick = {
            playerConnection?.playQueue(
              ListQueue(
                title = ep.show,
                items = listOf(song.toMediaMetadata().toMediaItem()),
                position = ep.positionMs,
              ),
            )
          },
        )
      }
    val followedEntries =
      followed.mapNotNull { show ->
        val id = show.playlist.browseId ?: return@mapNotNull null
        HomeEntry(
          key = "mine_$id",
          title = show.playlist.name,
          imageUrl = show.playlist.thumbnailUrl ?: show.thumbnails.firstOrNull(),
          onClick = { navController.navigate("online_playlist/$id") },
        )
      }
    fun playAll(list: List<SongItem>, title: String): (() -> Unit)? {
      val shown = list.filter { !unplayedOnly || !it.isPlayed() }
      if (shown.isEmpty()) return null
      return { playerConnection?.playQueue(ListQueue(title = title, items = shown.map { it.toMediaMetadata().toMediaItem() })) }
    }
    val latest = episodeEntries(newEpisodes, "Latest Episodes", group = true)
    val topEps = episodeEntries(topEpisodes, "Top Episodes")
    val recEps = episodeEntries(recEpisodes, "Recommended Episodes")
    val genreRows =
      PodcastGenres.filter { "pod_genre_${it.first}" == genreRowId }.map { (id, name, _) ->
        HomeRowData(
          "pod_genre_$id", name, "Podcasts about ${name.lowercase()}", HomeRowStyle.Cover,
          genreShows[name].orEmpty().map { showEntry(it) },
        )
      }
    genreRows + listOf(
      HomeRowData("pod_keep", "Keep Listening", "Episodes you started", HomeRowStyle.Compact2, keepEntries),
      HomeRowData("pod_shows", "Your Podcasts", "${followed.size} shows you follow", HomeRowStyle.Cover, followedEntries, homeLimit = 12),
      HomeRowData(
        "pod_latest", "Latest Episodes", "From shows you follow", HomeRowStyle.Video, latest,
        playAll = playAll(newEpisodes, "Latest Episodes"), homeLimit = 8,
        groupOrder = listOf("Today", "Yesterday", "This week", "Earlier"), isSongList = true,
      ),
      HomeRowData(
        "pod_top_eps", "Top Episodes", "Popular on YouTube Music", HomeRowStyle.Compact2, topEps,
        playAll = playAll(topEpisodes, "Top Episodes"), homeLimit = 12, isSongList = true,
      ),
      HomeRowData(
        "pod_rec_eps", "Recommended Episodes", "From shows you don't follow yet", HomeRowStyle.Compact2, recEps,
        playAll = playAll(recEpisodes, "Recommended Episodes"), homeLimit = 12, isSongList = true,
      ),
      HomeRowData("pod_rec_shows", "Recommended Podcasts", "Picked from what you follow and play", HomeRowStyle.Cover, recShows.map { showEntry(it) }, homeLimit = 12),
      HomeRowData("pod_top_shows", "Top Podcasts", "Popular right now", HomeRowStyle.Cover, topShows.mapIndexed { i, p -> showEntry(p, i + 1) }, homeLimit = 12),
    )
  }
}
