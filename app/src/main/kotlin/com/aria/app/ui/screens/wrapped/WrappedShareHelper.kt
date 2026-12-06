package com.aria.app.ui.screens.wrapped

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.createBitmap
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.aria.music.R
import com.aria.music.db.entities.Song
import com.aria.music.utils.ComposeToImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Song?.artistsText: String
  get() = this?.artists?.joinToString(", ") { it.name } ?: "Various Artists"

/** Authentic Spotify Wrapped colorway themes for recap posters. */
enum class WrappedPosterTheme(
  val displayName: String,
  val composeBg: Color,
  val composeAccent: Color,
  val composeHeadline: Color,
  val composeSecondary: Color,
  val bgInt: Int,
  val headlineInt: Int,
  val accentInt: Int,
  val secondaryInt: Int,
) {
  VIOLET_MINT(
    displayName = "Neon Violet",
    composeBg = Color(0xFF2810C0),
    composeAccent = Color(0xFF00F5D4),
    composeHeadline = Color(0xFFFFFFFF),
    composeSecondary = Color(0xFFD8B4FE),
    bgInt = 0xFF2810C0.toInt(),
    headlineInt = 0xFFFFFFFF.toInt(),
    accentInt = 0xFF00F5D4.toInt(),
    secondaryInt = 0xFFD8B4FE.toInt(),
  ),
  OBSIDIAN_GREEN(
    displayName = "Spotify Obsidian",
    composeBg = Color(0xFF121212),
    composeAccent = Color(0xFF1DB954),
    composeHeadline = Color(0xFFFFFFFF),
    composeSecondary = Color(0xFFA7A7A7),
    bgInt = 0xFF121212.toInt(),
    headlineInt = 0xFFFFFFFF.toInt(),
    accentInt = 0xFF1DB954.toInt(),
    secondaryInt = 0xFFA7A7A7.toInt(),
  ),
  FIRE_RED(
    displayName = "Crimson Gold",
    composeBg = Color(0xFFC41E3A),
    composeAccent = Color(0xFFFFDF00),
    composeHeadline = Color(0xFFFFFFFF),
    composeSecondary = Color(0xFFFECACA),
    bgInt = 0xFFC41E3A.toInt(),
    headlineInt = 0xFFFFFFFF.toInt(),
    accentInt = 0xFFFFDF00.toInt(),
    secondaryInt = 0xFFFECACA.toInt(),
  ),
  COBALT_BLUE(
    displayName = "Electric Cobalt",
    composeBg = Color(0xFF1E3A8A),
    composeAccent = Color(0xFF38BDF8),
    composeHeadline = Color(0xFFFFFFFF),
    composeSecondary = Color(0xFFBFDBFE),
    bgInt = 0xFF1E3A8A.toInt(),
    headlineInt = 0xFFFFFFFF.toInt(),
    accentInt = 0xFF38BDF8.toInt(),
    secondaryInt = 0xFFBFDBFE.toInt(),
  ),
  SUNSET_ORANGE(
    displayName = "Sunset Tangerine",
    composeBg = Color(0xFFC2410C),
    composeAccent = Color(0xFFFFFBEB),
    composeHeadline = Color(0xFFFFFFFF),
    composeSecondary = Color(0xFFFED7AA),
    bgInt = 0xFFC2410C.toInt(),
    headlineInt = 0xFFFFFFFF.toInt(),
    accentInt = 0xFFFFFBEB.toInt(),
    secondaryInt = 0xFFFED7AA.toInt(),
  ),
}

object WrappedShareHelper {

  private fun Paint.truncate(text: String, maxWidth: Float): String {
    if (measureText(text) <= maxWidth) return text
    var len = text.length
    while (len > 0 && measureText(text.take(len) + "…") > maxWidth) {
      len--
    }
    return if (len > 0) text.take(len) + "…" else ""
  }

  private fun drawRoundedBitmap(
    canvas: Canvas,
    bitmap: Bitmap,
    rect: RectF,
    cornerRadius: Float,
  ) {
    val scale =
      maxOf(rect.width() / bitmap.width.toFloat(), rect.height() / bitmap.height.toFloat())
    val scaledWidth = bitmap.width * scale
    val scaledHeight = bitmap.height * scale
    val dx = rect.left + (rect.width() - scaledWidth) / 2f
    val dy = rect.top + (rect.height() - scaledHeight) / 2f

    val matrix =
      Matrix().apply {
        setScale(scale, scale)
        postTranslate(dx, dy)
      }
    val shader =
      BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(matrix)
      }
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.shader = shader
        isFilterBitmap = true
      }
    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
  }

  suspend fun shareWrappedSummary(
    context: Context,
    data: WrappedData,
    posterTheme: WrappedPosterTheme = WrappedPosterTheme.VIOLET_MINT,
    isStoryFormat: Boolean = true,
  ) = WrappedStoryCards.share(context, data, posterTheme)
}
