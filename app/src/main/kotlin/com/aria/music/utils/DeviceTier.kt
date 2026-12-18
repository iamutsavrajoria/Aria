/*
 * Aria Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.aria.music.utils

import android.app.ActivityManager
import android.content.Context

/** Rough device class, decided once at start-up. Used to switch off effects weak devices can't draw. */
object DeviceTier {
  @Volatile var lowEnd: Boolean = false
    private set

  fun init(context: Context) {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    lowEnd = am != null && (am.isLowRamDevice || am.memoryClass <= 96)
  }
}
