package com.aria.music.utils

import android.content.Context
import android.content.res.Configuration

/**
 * Interface density control. Aria renders at a fixed base density (420 dpi) so it looks the same
 * on every phone, but never so large that the screen drops below 360dp wide (layouts clip there).
 * The user can pick a smaller or larger interface; the choice is kept in plain SharedPreferences
 * because it has to be read before the first screen exists.
 */
object UiScale {
  const val COMPACT = 0
  const val DEFAULT = 1
  const val COMFORTABLE = 2

  private const val PREFS = "aria_ui"
  private const val KEY = "interface_scale"
  private const val BASE_DPI = 420
  private const val MIN_WIDTH_DP = 360f

  private const val AUTO_KEY = "auto_scale"

  /**
   * The user's choice if they made one. Otherwise an automatic default decided once, from the
   * phone's real (un-overridden) screen: narrow/low-density screens that can't fit 420 dpi
   * without clipping start in Compact, everything else in Default.
   */
  fun get(context: Context): Int {
    val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (prefs.contains(KEY)) return prefs.getInt(KEY, DEFAULT)
    if (prefs.contains(AUTO_KEY)) return prefs.getInt(AUTO_KEY, DEFAULT)
    val config = context.resources.configuration
    val smallestPx = config.smallestScreenWidthDp * config.densityDpi / 160f
    val widthCap = (smallestPx * 160f / MIN_WIDTH_DP).toInt()
    val auto = if (widthCap < BASE_DPI) COMPACT else DEFAULT
    prefs.edit().putInt(AUTO_KEY, auto).apply()
    return auto
  }

  fun set(context: Context, value: Int) {
    context.applicationContext
      .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .edit()
      .putInt(KEY, value)
      .apply()
  }

  fun label(value: Int): String =
    when (value) {
      COMPACT -> "Compact"
      COMFORTABLE -> "Comfortable"
      else -> "Default"
    }

  fun next(value: Int): Int = (value + 1) % 3

  /** The density to render at for the given screen configuration. */
  fun densityFor(config: Configuration, scale: Int): Int {
    val smallestPx = config.smallestScreenWidthDp * config.densityDpi / 160f
    val widthCap = (smallestPx * 160f / MIN_WIDTH_DP).toInt()
    val capped = minOf(BASE_DPI, widthCap)
    return when (scale) {
      // Smaller interface: fewer, smaller elements; not limited by the width cap.
      COMPACT -> (capped * 0.85f).toInt()
      // Larger interface: still never below 360dp wide.
      COMFORTABLE -> minOf((BASE_DPI * 1.15f).toInt(), widthCap)
      else -> capped
    }
  }
}
