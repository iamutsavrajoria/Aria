package com.aria.music.utils

import android.util.Log
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import timber.log.Timber

/**
 * In-memory ring buffer of recent log lines so a user can copy a debug log from Settings,
 * even in release builds. Nothing is written to disk or sent anywhere.
 */
object LogBuffer {
  private const val MAX_LINES = 1500
  private val lines = ArrayDeque<String>(MAX_LINES)
  private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
  private val secret =
    Regex(
      "(sp_dc|sp_key|SAPISID|SID|HSID|SSID|APISID|__Secure-[A-Za-z0-9_-]+|Authorization|Bearer|access_?token|refresh_?token|password|cookie)([=:\\s\"]+)[^\\s\",;&]+",
      RegexOption.IGNORE_CASE,
    )

  fun add(priority: Int, tag: String?, message: String, t: Throwable?) {
    val level =
      when (priority) {
        Log.ERROR -> "E"
        Log.WARN -> "W"
        Log.INFO -> "I"
        else -> "D"
      }
    val body = buildString {
      append(message)
      if (t != null) append('\n').append(Log.getStackTraceString(t))
    }
    val line = "${timeFormat.format(Date())} $level/${tag ?: "-"}: ${secret.replace(body, "$1$2<redacted>")}"
    synchronized(lines) {
      if (lines.size >= MAX_LINES) lines.removeFirst()
      lines.addLast(line)
    }
  }

  fun dump(): String =
    synchronized(lines) {
      if (lines.isEmpty()) "No log lines recorded yet." else lines.joinToString("\n")
    }

  class Tree : Timber.Tree() {
    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
      if (priority >= Log.DEBUG) add(priority, tag, message, t)
    }
  }
}
