package com.aria.music.ui.screens

/**
 * Which Home sections show, and in what order. Stored as "group:1,group:0,..." in one preference.
 * Anything not listed falls back to its default, so new sections never break an old setting.
 */
object HomeLayout {
  class Group(val id: String, val title: String, val hint: String)

  val groups =
    listOf(
      Group("disc", "Disc carousel", "The spinning records at the top"),
      Group("shortcuts", "Shortcuts", "Quick access tiles"),
      Group("quick_picks", "Quick picks", "A short list to start playing"),
      Group("recommended", "Recommended for you", "A mix of YouTube Music and Spotify"),
      Group("top_tracks", "Your top tracks", "From what you play in Aria"),
      Group("top_artists", "Your top artists", "From what you play in Aria"),
      Group("playlists", "Your playlists", "YouTube Music playlists"),
      Group("spotify", "Spotify rows", "Your Spotify playlists, releases and feed"),
      Group("music_videos", "Music videos", ""),
      Group("mood", "Moods and genres", ""),
      Group("similar", "More like what you play", ""),
      Group("community", "From the community", ""),
      Group("listen_again", "Listen again", "YouTube Music: what you played recently"),
      Group("albums_for_you", "Albums for you", "YouTube Music"),
      Group("mixes", "Mixes and radios", "YouTube Music"),
      Group("new_releases", "New releases", "YouTube Music"),
      Group("charts", "Charts and trending", "YouTube Music"),
      Group("related_artists", "Artists you may like", "YouTube Music"),
      Group("youtube", "More from YouTube Music", "Everything else YouTube sends"),
    )

  private val balancedOn =
    setOf("disc", "quick_picks", "recommended", "top_tracks", "top_artists", "playlists", "spotify", "mood", "listen_again", "mixes")
  private val minimalOn = setOf("disc", "quick_picks", "recommended", "top_tracks", "playlists")

  data class Entry(val id: String, val enabled: Boolean)

  enum class Preset(val title: String) {
    MINIMAL("Minimal"),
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

  /** Spotify rows are capped unless "Everything" is on, so the page stays short. */
  const val SPOTIFY_ROW_CAP = 4
}
