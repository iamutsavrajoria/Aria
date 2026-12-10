package com.aria.music.ui.screens

/**
 * Which Home sections show, and in what order. Stored as "group:1,group:0,..." in one preference.
 * Anything not listed falls back to its default, so new sections never break an old setting.
 */
object HomeLayout {
  class Group(val id: String, val title: String, val hint: String, val source: String)

  val sources = listOf("main" to "Home rows", "extra" to "More rows")

  /** The 14 Home rows in their default order, then the extra rows that start switched off. */
  val groups =
    listOf(
      Group("disc", "Disc Carousel", "The spinning records at the top", "main"),
      Group("keep_listening", "Keep Listening", "Pick up where you left off", "main"),
      Group("top_tracks", "Top Tracks", "The songs you play most", "main"),
      Group("top_artists", "Top Artists", "The artists you play most", "main"),
      Group("your_playlists", "Your Playlists", "Playlists you made", "main"),
      Group("mfy_spotify", "Made For You (Spotify)", "Spotify's mixes for you", "main"),
      Group("mfy_youtube", "Made For You (YouTube Music)", "YouTube Music's mixes for you", "main"),
      Group("rec_songs", "Recommended For You (Songs)", "Songs close to your taste", "main"),
      Group("rec_playlists", "Recommended For You (Playlists)", "Playlists for your taste", "main"),
      Group("discover_songs", "Discover New Songs", "Songs you have not played", "main"),
      Group("discover_artists", "Discover New Artists", "Artists you have not played", "main"),
      Group("new_releases", "New Releases", "Fresh songs and albums", "main"),
      Group("community", "Community Playlists", "Playlists made by other people", "main"),
      Group("music_videos", "Music Videos", "Videos from your artists", "main"),
      Group("shortcuts", "Shortcuts", "Quick access tiles", "extra"),
      Group("forgotten", "Forgotten Favourites", "Songs you loved and stopped playing", "extra"),
      Group("mood", "Moods and Genres", "", "extra"),
      Group("more_spotify", "More from Spotify", "Other Spotify home rows", "extra"),
      Group("more_youtube", "More from YouTube Music", "Everything else YouTube sends", "extra"),
    )

  private val mainIds = groups.filter { it.source == "main" }.map { it.id }.toSet()
  private val balancedOn =
    setOf(
      "disc", "keep_listening", "top_tracks", "top_artists", "your_playlists", "mfy_spotify",
      "mfy_youtube", "rec_songs", "new_releases",
    )
  private val minimalOn = setOf("disc", "keep_listening", "top_tracks", "mfy_spotify", "mfy_youtube")

  data class Entry(val id: String, val enabled: Boolean)

  enum class Preset(val title: String) {
    MINIMAL("Minimalist"),
    BALANCED("Balanced"),
    EVERYTHING("Everything"),
  }

  fun preset(p: Preset): List<Entry> {
    val on =
      when (p) {
        Preset.MINIMAL -> minimalOn
        Preset.BALANCED -> balancedOn
        Preset.EVERYTHING -> groups.map { it.id }.toSet()
      }
    return groups.map { Entry(it.id, it.id in on) }
  }

  /** A fresh install shows the 14 Home rows; the extra rows start switched off. */
  fun defaults(): List<Entry> = groups.map { Entry(it.id, it.id in mainIds) }

  private const val VERSION = "v3;"

  fun parse(raw: String): List<Entry> {
    // Settings saved by older versions used other row names: start from the new defaults.
    if (!raw.startsWith(VERSION)) return defaults()
    val seen = LinkedHashMap<String, Boolean>()
    raw.removePrefix(VERSION).split(",").forEach { part ->
      val bits = part.split(":")
      if (bits.size == 2 && groups.any { it.id == bits[0] }) seen[bits[0]] = bits[1] == "1"
    }
    groups.forEach { if (it.id !in seen) seen[it.id] = it.id in mainIds }
    return seen.map { Entry(it.key, it.value) }
  }

  fun encode(entries: List<Entry>): String =
    VERSION + entries.joinToString(",") { "${it.id}:${if (it.enabled) 1 else 0}" }
}
