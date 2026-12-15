/*
 * AriaMusic (2026)
 * © Chartreux Westia — github.com/koiverse
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * WebView authentication handling adapted from Vivi Music (vivimusic Project (C) 2026, GPL-3.0)
 * https://github.com/vivizzz007/vivi-music
 */
package com.aria.music.ui.screens
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.R
import com.aria.music.spotify.SpotifyAuth
import com.aria.music.spotifyimport.SpotifyImportProgressUi
import com.aria.music.spotifyimport.SpotifyImportSourceType
import com.aria.music.spotifyimport.SpotifyImportSourceUi
import com.aria.music.spotifyimport.SpotifyImportSummaryUi
import com.aria.music.spotifyimport.SpotifyImportUiState
import com.aria.music.spotifyimport.SpotifyImportViewModel
import com.aria.music.ui.component.DefaultDialog
import com.aria.music.ui.component.IconButton
import com.aria.music.ui.component.Material3SettingsGroup
import com.aria.music.ui.component.Material3SettingsItem
import com.aria.music.ui.utils.backToMain

/**
 * Import a Spotify playlist from a pasted link. Adds it as a source and imports it straight away.
 * Shows progress, errors and the result itself.
 */
@Composable
fun SpotifyLinkImportHost(
  viewModel: SpotifyImportViewModel,
  show: Boolean,
  onDismiss: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var pending by remember { mutableStateOf(false) }

  // Once the link has been resolved to a playlist, import it.
  LaunchedEffect(pending, state.isLoading, state.errorMessage, state.progress) {
    if (!pending) return@LaunchedEffect
    if (state.errorMessage != null) {
      pending = false
    } else if (!state.isLoading && state.progress == null && state.selectedSourceIds.isNotEmpty()) {
      pending = false
      viewModel.importSelectedSources()
    }
  }

  if (show) {
    SpotifyAddByLinkDialog(
      enabled = !state.isLoading && state.progress == null,
      onDismiss = onDismiss,
      onAdd = { link ->
        onDismiss()
        pending = true
        viewModel.clearSelection()
        viewModel.addPlaylistByUrl(link)
      },
    )
  }
  state.errorMessage?.let { SpotifyErrorDialog(message = it, onDismiss = { viewModel.dismissError() }) }
  state.summary?.let { SpotifyImportSummaryDialog(summary = it, onDismiss = { viewModel.dismissSummary() }) }
  state.progress?.let { SpotifyImportProgressDialog(progress = it, onCancel = { viewModel.cancelImport() }) }
}

@Composable
private fun SpotifyImportProgressDialog(
  progress: SpotifyImportProgressUi,
  onCancel: () -> Unit,
) {
  DefaultDialog(
    onDismiss = onCancel,
    title = { Text(stringResource(R.string.spotify_import_in_progress)) },
    buttons = { TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) } },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        stringResource(
          R.string.spotify_import_progress_step,
          progress.sourceTitle,
          progress.completedSources,
          progress.totalSources,
          progress.matchedTracks,
          progress.totalTracks,
        ),
      )
      LinearProgressIndicator(
        progress = { progress.percent.toFloat() / 100f },
        modifier = Modifier.fillMaxWidth().clip(CircleShape),
      )
    }
  }
}

@Composable
private fun SpotifyAddByLinkDialog(
  enabled: Boolean,
  onDismiss: () -> Unit,
  onAdd: (String) -> Unit,
) {
  var link by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue("")) }

  com.aria.music.ui.component.TextFieldDialog(
    icon = { Icon(painter = painterResource(R.drawable.link), contentDescription = null) },
    title = {
      Column {
        Text(text = stringResource(R.string.spotify_import_by_link))
        Text(
          text = stringResource(R.string.spotify_import_by_link_desc),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
    },
    initialTextFieldValue = link,
    autoFocus = true,
    placeholder = { Text(stringResource(R.string.spotify_import_by_link_hint)) },
    onDismiss = onDismiss,
    onDone = { finalUrl ->
      if (enabled && finalUrl.isNotBlank()) {
        onAdd(finalUrl)
      }
    },
  )
}

@Composable
private fun SpotifyErrorDialog(
  message: String,
  onDismiss: () -> Unit,
) {
  DefaultDialog(
    onDismiss = onDismiss,
    title = { Text("Import failed") },
    buttons = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SpotifyImportSummaryDialog(
  summary: SpotifyImportSummaryUi,
  onDismiss: () -> Unit,
) {
  DefaultDialog(
    onDismiss = onDismiss,
    title = { Text(stringResource(R.string.spotify_import_complete)) },
    buttons = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text =
          stringResource(
            R.string.spotify_import_summary,
            summary.sourceCount,
            summary.importedTracks,
            summary.failedTracks,
          ),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
      )
      summary.sources.forEach { source ->
        Text(
          text =
            stringResource(
              R.string.spotify_source_summary,
              source.title,
              source.importedTracks,
              source.totalTracks,
            ),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
