package com.aria.app.spotify

import android.content.Context
import android.content.SharedPreferences

/**
 * Persistent Spotify track id -> YouTube video id matches.
 * Manual overrides are kept separately and always win over automatic matches.
 */
object SpotifyMatchStore {
  @Volatile private var prefs: SharedPreferences? = null

  fun init(context: Context) {
    if (prefs == null) {
      prefs = context.applicationContext.getSharedPreferences("aria_spotify_matches", Context.MODE_PRIVATE)
    }
  }

  fun manual(spotifyId: String): String? = prefs?.getString("m:$spotifyId", null)

  fun auto(spotifyId: String): String? = prefs?.getString("a:$spotifyId", null)

  fun saveAuto(spotifyId: String, videoId: String) {
    if (spotifyId.isBlank() || videoId.isBlank()) return
    prefs?.edit()?.putString("a:$spotifyId", videoId)?.apply()
  }

  fun saveManual(spotifyId: String, videoId: String) {
    if (spotifyId.isBlank() || videoId.isBlank()) return
    prefs?.edit()?.putString("m:$spotifyId", videoId)?.apply()
  }

  fun clear(spotifyId: String) {
    prefs?.edit()?.remove("m:$spotifyId")?.remove("a:$spotifyId")?.apply()
  }

  fun clearAutomatic() {
    val p = prefs ?: return
    val e = p.edit()
    p.all.keys.filter { it.startsWith("a:") }.forEach { e.remove(it) }
    e.apply()
  }
}
