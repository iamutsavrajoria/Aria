package com.aria.music.utils

import com.aria.music.db.entities.Artist
import com.aria.music.db.entities.Song

/** Podcast episodes live in the Podcasts tab; the music tabs and the taste engine skip them. */
fun Song.isPodcastEpisode(): Boolean =
  id in PodcastProgress.entries.value.keys || artists.any { it.id.startsWith("MPSP") }

fun Artist.isPodcastShow(): Boolean = id.startsWith("MPSP")
