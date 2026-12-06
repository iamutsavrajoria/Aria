package com.aria.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.clickable

/** What a first-run theme choice sets. Everything stays editable in Settings → Look & feel. */
enum class ThemeChoice(val title: String, val description: String) {
  DYNAMIC_AMOLED(
    "Dynamic AMOLED",
    "Pure black, with colours that follow the cover of the song that's playing. Recommended.",
  ),
  DARK("Dark", "Dark grey surfaces with your accent colour."),
  LIGHT("Light", "Bright surfaces with your accent colour."),
  SYSTEM("Follow system", "Switches between light and dark with your phone."),
}

@Composable
fun ThemeChoiceDialog(onChoose: (ThemeChoice) -> Unit) {
  Dialog(onDismissRequest = { onChoose(ThemeChoice.DYNAMIC_AMOLED) }) {
    androidx.compose.material3.Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
      Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pick a look", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
          "You can change all of this later in Settings.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        ThemeChoice.entries.forEach { choice ->
          val primary = choice == ThemeChoice.DYNAMIC_AMOLED
          OutlinedCard(
            shape = RoundedCornerShape(18.dp),
            border =
              BorderStroke(
                if (primary) 2.dp else 1.dp,
                if (primary) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            modifier = Modifier.fillMaxWidth().clickable { onChoose(choice) },
          ) {
            Column(Modifier.padding(14.dp)) {
              Text(choice.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                choice.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
