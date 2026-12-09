package com.aria.app.ui.screens.wrapped

import androidx.compose.runtime.Immutable
import com.aria.music.db.entities.Album
import com.aria.music.db.entities.Artist
import com.aria.music.db.entities.Song
import com.aria.music.db.entities.SongWithStats

enum class WrappedTimeRange(val label: String) {
  THIS_YEAR("This Year"),
  LAST_YEAR("Last Year"),
  ALL_TIME("All Time"),
  MONTHLY("Monthly"),
  YEARLY("Yearly"),
}

@Immutable
data class WrappedData(
  val timeRange: WrappedTimeRange,
  val yearLabel: String,
  val totalPlayTimeMs: Long,
  val totalMinutes: Long = totalPlayTimeMs / 60000L,
  val uniqueSongsCount: Int,
  val uniqueArtistsCount: Int,
  val uniqueAlbumsCount: Int,
  val topSong: Song?,
  val topSongStats: SongWithStats?,
  val top5Songs: List<Song>,
  val top5SongsStats: List<SongWithStats>,
  val topArtist: Artist?,
  val top5Artists: List<Artist>,
  val topAlbum: Album?,
  val top5Albums: List<Album>,
  val dominantVibe: String = "Diverse Explorer",
)

/** One Wrapped that can be opened: a whole month or a whole year. */
data class WrappedPeriod(
  val key: String,
  val label: String,
  val range: WrappedTimeRange,
  val from: Long,
  val to: Long,
  val open: Boolean,
)

sealed interface WrappedUiState {
  data class Closed(val monthlyOpens: String, val yearlyOpens: String) : WrappedUiState

  data class Choose(val options: List<WrappedPeriod>) : WrappedUiState

  object Loading : WrappedUiState

  data class InsufficientData(
    val songsPlayed: Int,
    val minSongsRequired: Int = 3,
  ) : WrappedUiState

  data class Ready(val data: WrappedData) : WrappedUiState
}
