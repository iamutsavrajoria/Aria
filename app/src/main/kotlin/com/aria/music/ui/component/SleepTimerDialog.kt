package com.aria.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aria.music.R

/**
 * Sleep timer with one-tap presets. [onStart] gets the minutes, or -1 for "end of this song".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepTimerDialog(
  onDismiss: () -> Unit,
  onStart: (minutes: Int) -> Unit,
) {
  val presets =
    listOf(10 to "10 min", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "1 hour", -1 to "End of song")
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(painter = painterResource(R.drawable.bedtime), contentDescription = null) },
    title = { Text("Sleep timer") },
    text = {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        presets.forEach { (minutes, label) ->
          FilterChip(
            selected = false,
            onClick = {
              onDismiss()
              onStart(minutes)
            },
            label = { Text(label, style = MaterialTheme.typography.labelLarge) },
          )
        }
      }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(android.R.string.cancel)) } },
  )
}
