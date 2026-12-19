/*
 * Aria Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.aria.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aria.music.playback.AudioExportService
import com.aria.music.playback.AudioExportService.ExportEvent

/**
 * Dialog that follows the liquid glass setting: frosted surface plus a real blur of the screen
 * behind it (Android 12+). With glass off, or on devices where glass is disabled, it is a plain
 * themed card.
 */
@Composable
private fun GlassStatusDialog(
  title: String,
  onDismiss: () -> Unit,
  buttonLabel: String,
  content: @Composable () -> Unit,
) {
  val glass = useGlassSurfaces()
  val shape = RoundedCornerShape(28.dp)
  Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = true)) {
    if (glass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val window = (LocalView.current.parent as? DialogWindowProvider)?.window
      SideEffect {
        if (window != null) {
          window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
          val params = window.attributes
          params.blurBehindRadius = 30
          window.attributes = params
        }
      }
    }
    val contentColor = glassCardContentColor()
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .then(
            if (glass) Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f), shape)
            else Modifier
          )
          .glassCard(shape, tint = MaterialTheme.colorScheme.surfaceContainerHigh.takeIf { !glass })
          .padding(24.dp),
    ) {
      CompositionLocalProvider(LocalContentColor provides contentColor) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        content()
        Spacer(Modifier.height(20.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(buttonLabel, color = contentColor) }
        }
      }
    }
  }
}

/** Shows "Exporting…" while an MP3 export runs and a second popup when it finishes or fails. */
@Composable
fun ExportStatusHost() {
  var state by remember { mutableStateOf<ExportEvent?>(null) }
  LaunchedEffect(Unit) { AudioExportService.events.collect { state = it } }

  when (val s = state) {
    is ExportEvent.Started ->
      GlassStatusDialog(title = "Exporting", onDismiss = { state = null }, buttonLabel = "Hide") {
        Column {
          Text(s.title)
          Spacer(Modifier.height(16.dp))
          CircularProgressIndicator()
        }
      }
    is ExportEvent.Finished ->
      GlassStatusDialog(
        title = if (s.success) "Exported" else "Export failed",
        onDismiss = { state = null },
        buttonLabel = "OK",
      ) {
        Text(
          if (s.success) "${s.title} was saved to Music/Aria."
          else "${s.title} could not be exported. ${s.detail.orEmpty()}",
        )
      }
    null -> Unit
  }
}
