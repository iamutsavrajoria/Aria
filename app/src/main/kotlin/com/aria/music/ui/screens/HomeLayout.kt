package com.aria.music.ui.screens

/**
 * Which Home sections show, and in what order. Stored as "group:1,group:0,..." in one preference.
 * Anything not listed falls back to its default, so new sections never break an old setting.
 */
object HomeLayout {
  class Group(val id: String, val title: String, val hint: String, val source: String)

  val sources = listOf("aria" to "Aria", "spotify" to "Spotify", "youtube" to "YouTube Music")

  val groups =
    listOf(
      Group("disc", "Disc carousel", "The spinning records at the top", "aria"),
      Group("shortcuts", "Shortcuts", "Quick access tiles", "aria"),
      Group("recommended", "Made for you", "Picks built from what you play", "aria"),
      Group("top_tracks", "Top songs", "From what you play in Aria", "aria"),
      Group("top_artists", "Top artists", "From what you play in Aria", "aria"),
      Group("forgotten", "Forgotten favourites", "Songs you loved and stopped playing", "aria"),
      Group("sp_feed", "Jump back in, Daily Mixes and more", "Spotify's own home rows", "spotify"),
      Group("sp_playlists", "Your playlists", "Your Spotify playlists", "spotify"),
      Group("sp_releases", "New releases", "From artists you follow", "spotify"),
      Group("quick_picks", "Quick picks", "A short list to start playing", "youtube"),
      Group("playlists", "Your playlists", "YouTube Music playlists", "youtube"),
      Group("music_videos", "Music videos", "", "youtube"),
      Group("mood", "Moods and genres", "", "youtube"),
      Group("similar", "More like what you play", "", "youtube"),
      Group("community", "From the community", "", "youtube"),
      Group("listen_again", "Listen again", "What you played recently", "youtube"),
      Group("albums_for_you", "Albums for you", "", "youtube"),
      Group("mixes", "Mixes and radios", "", "youtube"),
      Group("new_releases", "New releases", "", "youtube"),
      Group("charts", "Charts and trending", "", "youtube"),
      Group("related_artists", "Artists you may like", "", "youtube"),
      Group("youtube", "More from YouTube Music", "Everything else YouTube sends", "youtube"),
    )

  private val balancedOn =
    setOf(
      "disc", "quick_picks", "recommended", "top_tracks", "top_artists", "playlists", "mood",
      "listen_again", "mixes", "sp_feed", "sp_playlists",
    )
  private val minimalOn = setOf("disc", "quick_picks", "recommended", "top_tracks", "sp_feed")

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

  fun parse(raw: String): List<Entry> {
    if (raw.isBlank()) return preset(Preset.BALANCED)
    val seen = LinkedHashMap<String, Boolean>()
    raw.split(",").forEach { part ->
      val bits = part.split(":")
      if (bits.size == 2 && groups.any { it.id == bits[0] }) seen[bits[0]] = bits[1] == "1"
    }
    // Groups added in later versions go at the end, switched off.
    groups.forEach { if (it.id !in seen) seen[it.id] = false }
    return seen.map { Entry(it.key, it.value) }
  }

  fun encode(entries: List<Entry>): String =
    entries.joinToString(",") { "${it.id}:${if (it.enabled) 1 else 0}" }
}
