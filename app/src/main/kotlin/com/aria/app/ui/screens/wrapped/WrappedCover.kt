package com.aria.app.ui.screens.wrapped

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

/** The generated playlist cover: "Wrapped" over the year or month, on Aria's Wrapped gradient. */
object WrappedCover {
  fun create(context: Context, label: String): File? =
    runCatching {
      val size = 1024
      val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
      val c = Canvas(bmp)
      val bg =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          shader =
            LinearGradient(
              0f, 0f, size.toFloat(), size.toFloat(),
              intArrayOf(0xFFB8452F.toInt(), 0xFF7D2150.toInt(), 0xFF2A1240.toInt()),
              null,
              Shader.TileMode.CLAMP,
            )
        }
      c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)
      val word =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = 0xFFFFB27A.toInt()
          textSize = 96f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          letterSpacing = 0.25f
        }
      c.drawText("WRAPPED", 80f, 200f, word)
      val big =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = android.graphics.Color.WHITE
          textSize = if (label.length > 5) 150f else 300f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val words = label.split(" ")
      var y = 700f
      words.forEach { w ->
        c.drawText(w, 80f, y, big)
        y += big.textSize * 1.05f
      }
      val dir = File(context.filesDir, "wrapped_covers").apply { mkdirs() }
      val f = File(dir, "wrapped_${label.replace(' ', '_')}.png")
      FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
      f
    }.getOrNull()
}
