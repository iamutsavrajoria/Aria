/*
 * Aria Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.aria.music.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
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

/** Shows "Exporting…" while an MP3 export runs and a second popup when it finishes or fails. */
@Composable
fun ExportStatusHost() {
  var state by remember { mutableStateOf<ExportEvent?>(null) }
  LaunchedEffect(Unit) { AudioExportService.events.collect { state = it } }

  when (val s = state) {
    is ExportEvent.Started ->
      AlertDialog(
        onDismissRequest = { state = null },
        title = { Text("Exporting") },
        text = {
          Column {
            Text(s.title)
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator()
          }
        },
        confirmButton = { TextButton(onClick = { state = null }) { Text("Hide") } },
      )
    is ExportEvent.Finished ->
      AlertDialog(
        onDismissRequest = { state = null },
        title = { Text(if (s.success) "Exported" else "Export failed") },
        text = {
          Text(
            if (s.success) "${s.title} was saved to Music/Aria."
            else "${s.title} could not be exported. ${s.detail.orEmpty()}",
          )
        },
        confirmButton = { TextButton(onClick = { state = null }) { Text("OK") } },
      )
    null -> Unit
  }
}
