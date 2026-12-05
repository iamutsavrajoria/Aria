package com.aria.music.playback

import com.aria.music.db.entities.SongEntity

interface ISyncUtils {
  fun likeSong(song: SongEntity)
}
