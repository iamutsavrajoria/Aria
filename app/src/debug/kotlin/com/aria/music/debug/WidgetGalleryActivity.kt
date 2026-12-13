package com.aria.music.debug

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Debug only: shows the widget at position "index" so it can be screenshotted. */
class WidgetGalleryActivity : Activity() {
  private val host by lazy { AppWidgetHost(applicationContext, 4242) }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val manager = AppWidgetManager.getInstance(this)
    val providers =
      manager.getInstalledProvidersForPackage(packageName, null).sortedBy { it.provider.className }
    val info = providers.getOrNull(intent.getIntExtra("index", 0))
    if (info == null) {
      finish()
      return
    }
    val density = resources.displayMetrics.density
    val maxWidth = resources.displayMetrics.widthPixels - (32 * density).toInt()
    val width = info.minWidth.coerceIn((72 * density).toInt(), maxWidth)
    val height = info.minHeight.coerceAtLeast((72 * density).toInt())
    val options =
      Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, (width / density).toInt())
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, (width / density).toInt())
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, (height / density).toInt())
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, (height / density).toInt())
      }
    val id = host.allocateAppWidgetId()
    val bound = manager.bindAppWidgetIdIfAllowed(id, info.provider, options)
    Log.i("WidgetGallery", "count=${providers.size} name=${info.provider.className} bound=$bound")

    val root =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.rgb(32, 30, 40))
      }
    root.addView(
      TextView(this).apply {
        text = info.provider.className.substringAfterLast('.')
        setTextColor(Color.WHITE)
        textSize = 16f
        setPadding(0, 0, 0, (16 * density).toInt())
      })
    root.addView(
      host.createView(applicationContext, id, info).apply { setAppWidget(id, info) },
      LinearLayout.LayoutParams(width, height))
    setContentView(root)
  }

  override fun onStart() {
    super.onStart()
    host.startListening()
  }

  override fun onStop() {
    host.stopListening()
    super.onStop()
  }
}
