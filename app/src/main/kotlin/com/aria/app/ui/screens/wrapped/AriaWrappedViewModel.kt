package com.aria.app.ui.screens.wrapped

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.aria.music.db.MusicDatabase
import com.aria.music.db.entities.PlaylistEntity
import com.aria.music.db.entities.PlaylistSongMap
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class AriaWrappedViewModel
@Inject
constructor(
  @ApplicationContext private val context: Context,
  val database: MusicDatabase,
) : ViewModel() {

  private val _selectedRange = MutableStateFlow(WrappedTimeRange.THIS_YEAR)
  val selectedRange: StateFlow<WrappedTimeRange> = _selectedRange.asStateFlow()

  private val _uiState = MutableStateFlow<WrappedUiState>(WrappedUiState.Loading)
  val uiState: StateFlow<WrappedUiState> = _uiState.asStateFlow()

  private val _isPlaylistSaving = MutableStateFlow(false)
  val isPlaylistSaving: StateFlow<Boolean> = _isPlaylistSaving.asStateFlow()

  private val _playlistSaved = MutableStateFlow(false)
  val playlistSaved: StateFlow<Boolean> = _playlistSaved.asStateFlow()

  private val prefs by lazy { context.getSharedPreferences("aria_wrapped", Context.MODE_PRIVATE) }
  private var currentPeriod: WrappedPeriod? = null

  init {
    decide()
  }

  private fun ms(d: LocalDateTime) = d.toInstant(ZoneOffset.UTC).toEpochMilli()

  private fun monthPeriod(ym: YearMonth, open: Boolean) =
    WrappedPeriod(
      key = "M-$ym",
      label =
        "${ym.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)} ${ym.year}",
      range = WrappedTimeRange.MONTHLY,
      from = ms(ym.atDay(1).atStartOfDay()),
      to = ms(ym.atEndOfMonth().atTime(23, 59, 59)),
      open = open,
    )

  private fun yearPeriod(y: Int, open: Boolean) =
    WrappedPeriod(
      key = "Y-$y",
      label = y.toString(),
      range = WrappedTimeRange.YEARLY,
      from = ms(LocalDate.of(y, 1, 1).atStartOfDay()),
      to = ms(LocalDate.of(y, 12, 31).atTime(23, 59, 59)),
      open = open,
    )

  /**
   * Monthly Wrapped can be made on days 1-5 of the next month, yearly Wrapped during December.
   * One that was already made stays viewable after its window closes.
   */
  private fun decide() {
    val today = LocalDate.now()
    val list = mutableListOf<WrappedPeriod>()
    if (today.dayOfMonth <= 5) list += monthPeriod(YearMonth.from(today).minusMonths(1), true)
    if (today.monthValue == 12) list += yearPeriod(today.year, true)
    val made = prefs.getStringSet("made", emptySet()).orEmpty()
    made.forEach { k ->
      if (list.none { it.key == k }) {
        runCatching {
          if (k.startsWith("M-")) list += monthPeriod(YearMonth.parse(k.removePrefix("M-")), false)
          else if (k.startsWith("Y-")) list += yearPeriod(k.removePrefix("Y-").toInt(), false)
        }
      }
    }
    val sorted = list.sortedByDescending { it.from }
    when {
      sorted.isEmpty() -> {
        val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.ENGLISH)
        _uiState.value =
          WrappedUiState.Closed(
            monthlyOpens = today.withDayOfMonth(1).plusMonths(1).format(fmt),
            yearlyOpens = LocalDate.of(today.year, 12, 1).let { if (today.isBefore(it)) it else it.plusYears(1) }.format(fmt),
          )
      }
      sorted.size == 1 -> loadPeriod(sorted.first())
      else -> _uiState.value = WrappedUiState.Choose(sorted)
    }
  }

  fun choose(period: WrappedPeriod) = loadPeriod(period)

  /** Kept for the legacy screen; the period is now decided by the date. */
  fun setTimeRange(range: WrappedTimeRange) = Unit

  fun loadPeriod(period: WrappedPeriod) {
    currentPeriod = period
    if (period.open) {
      prefs.edit().putStringSet("made", (prefs.getStringSet("made", emptySet()).orEmpty() + period.key)).apply()
    }
    loadWrappedData(period.range, period.from, period.to, period.label)
  }

  fun loadWrappedData(range: WrappedTimeRange) = Unit

  private fun loadWrappedData(range: WrappedTimeRange, fromTimeStamp: Long, toTimeStamp: Long, yearLabel: String) {
    viewModelScope.launch(Dispatchers.IO) {
      _uiState.value = WrappedUiState.Loading
      _selectedRange.value = range

      val uniqueSongsCount = database.getUniqueSongCountInRange(fromTimeStamp, toTimeStamp).first()

      if (uniqueSongsCount < 3) {
        _uiState.value =
          WrappedUiState.InsufficientData(songsPlayed = uniqueSongsCount, minSongsRequired = 3)
        return@launch
      }

      val totalPlayTimeMs =
        database.getTotalPlayTimeInRange(fromTimeStamp, toTimeStamp).first() ?: 0L
      val uniqueArtistsCount =
        database.getUniqueArtistCountInRange(fromTimeStamp, toTimeStamp).first()
      val uniqueAlbumsCount =
        database.getUniqueAlbumCountInRange(fromTimeStamp, toTimeStamp).first()

      val topSongsStats =
        database
          .mostPlayedSongsStats(
            fromTimeStamp = fromTimeStamp,
            limit = 50,
            toTimeStamp = toTimeStamp,
          )
          .first()

      val topSongs =
        database
          .mostPlayedSongs(
            fromTimeStamp = fromTimeStamp,
            limit = 50,
            toTimeStamp = toTimeStamp,
          )
          .first()

      val topArtists =
        database
          .mostPlayedArtists(
            fromTimeStamp = fromTimeStamp,
            limit = 10,
            toTimeStamp = toTimeStamp,
          )
          .first()

      val topAlbums =
        database
          .mostPlayedAlbums(
            fromTimeStamp = fromTimeStamp,
            limit = 10,
            toTimeStamp = toTimeStamp,
          )
          .first()

      val topSong = topSongs.firstOrNull()
      val topSongStat =
        topSongsStats.firstOrNull { it.id == topSong?.id } ?: topSongsStats.firstOrNull()
      val topArtist = topArtists.firstOrNull()
      val topAlbum = topAlbums.firstOrNull()

      val totalMinutes = totalPlayTimeMs / 60000L
      val dominantVibe =
        when {
          totalMinutes > 5000L -> "Certified Audiophile"
          uniqueArtistsCount > 30 -> "Musical Nomad"
          uniqueSongsCount > 100 -> "Infinite Playlist Curator"
          topArtist != null && (topArtist.timeListened ?: 0) > (totalPlayTimeMs / 3) ->
            "Devoted Superfan"
          else -> "Sonic Explorer"
        }

      val wrappedData =
        WrappedData(
          timeRange = range,
          yearLabel = yearLabel,
          totalPlayTimeMs = totalPlayTimeMs,
          totalMinutes = totalMinutes,
          uniqueSongsCount = uniqueSongsCount,
          uniqueArtistsCount = uniqueArtistsCount,
          uniqueAlbumsCount = uniqueAlbumsCount,
          topSong = topSong,
          topSongStats = topSongStat,
          top5Songs = topSongs.take(5),
          top5SongsStats = topSongsStats.take(5),
          topArtist = topArtist,
          top5Artists = topArtists.take(5),
          topAlbum = topAlbum,
          top5Albums = topAlbums.take(5),
          dominantVibe = dominantVibe,
        )

      _uiState.value = WrappedUiState.Ready(wrappedData)
    }
  }

  fun createWrappedPlaylist(data: WrappedData, onComplete: (Boolean) -> Unit) {
    if (_isPlaylistSaving.value) return
    _isPlaylistSaving.value = true

    viewModelScope.launch(Dispatchers.IO) {
      try {
        val playlistName = "Wrapped ${data.yearLabel}"
        val period = currentPeriod
        val coverFile = WrappedCover.create(context, data.yearLabel)
        val playlistEntity =
          PlaylistEntity(
            name = playlistName,
            bookmarkedAt = LocalDateTime.now(),
            isLocal = true,
            isEditable = true,
            thumbnailUrl = coverFile?.let { "file://" + it.absolutePath },
          )
        database.insert(playlistEntity)
        val playlistId = playlistEntity.id

        val from = period?.from ?: 0L
        val to = period?.to ?: Long.MAX_VALUE
        val songsToInsert =
          database.mostPlayedSongs(fromTimeStamp = from, limit = 100, toTimeStamp = to)
            .first()
            .ifEmpty { data.top5Songs }

        songsToInsert.take(100).forEachIndexed { index, song ->
          database.insert(
            PlaylistSongMap(playlistId = playlistId, songId = song.id, position = index),
          )
        }

        _playlistSaved.value = true
        _isPlaylistSaving.value = false
        withContext(Dispatchers.Main) {
          onComplete(true)
        }
      } catch (e: Exception) {
        _isPlaylistSaving.value = false
        withContext(Dispatchers.Main) {
          onComplete(false)
        }
      }
    }
  }
}
