package com.aria.music.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.aria.music.R
import com.aria.music.constants.HomeLayoutKey
import com.aria.music.ui.screens.HomeLayout
import com.aria.music.utils.rememberPreference

/** Pick which Home sections show and in what order. Takes effect straight away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeLayoutScreen(navController: NavController) {
  val (raw, setRaw) = rememberPreference(HomeLayoutKey, "")
  val entries = HomeLayout.parse(raw)
  val (source, setSource) = rememberPreference(com.aria.music.constants.HomeSourceKey, "all")
  val save: (List<HomeLayout.Entry>) -> Unit = { setRaw(HomeLayout.encode(it)) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Customise Home", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
  ) { inner ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(inner),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Home shows only what you switch on, in the order you set. Nothing is shuffled.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text("Show music from", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to "Spotify + YouTube", "spotify" to "Spotify only", "youtube" to "YouTube only")
              .forEach { (id, label) ->
                FilterChip(selected = source == id, onClick = { setSource(id) }, label = { Text(label) })
              }
          }
          Text("Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeLayout.Preset.entries.forEach { p ->
              FilterChip(
                selected = false,
                onClick = { save(HomeLayout.preset(p)) },
                label = { Text(p.title) },
              )
            }
          }
        }
      }
      itemsIndexed(entries, key = { _, e -> e.id }) { index, entry ->
        val group = HomeLayout.groups.first { it.id == entry.id }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(16.dp))
              .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        ) {
          Column(Modifier.weight(1f)) {
            Text(group.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (group.hint.isNotBlank()) {
              Text(
                group.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(
            enabled = index > 0,
            onClick = {
              save(entries.toMutableList().also { it.add(index - 1, it.removeAt(index)) })
            },
          ) {
            Icon(painterResource(R.drawable.expand_less), contentDescription = "Move up")
          }
          IconButton(
            enabled = index < entries.lastIndex,
            onClick = {
              save(entries.toMutableList().also { it.add(index + 1, it.removeAt(index)) })
            },
          ) {
            Icon(painterResource(R.drawable.expand_more), contentDescription = "Move down")
          }
          Switch(
            checked = entry.enabled,
            onCheckedChange = { on ->
              save(entries.map { if (it.id == entry.id) it.copy(enabled = on) else it })
            },
          )
          androidx.compose.foundation.layout.Spacer(Modifier.padding(end = 8.dp))
        }
      }
    }
  }
}
