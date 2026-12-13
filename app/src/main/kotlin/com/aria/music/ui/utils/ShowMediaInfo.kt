package com.aria.music.ui.utils

import com.aria.music.ui.component.glassSecondaryButtonColors
import com.aria.music.ui.component.glassIfOn
import com.aria.music.ui.component.glassCard
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import android.content.ClipData
import android.content.ClipboardManager
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.innertube.YouTube
import com.music.innertube.models.MediaInfo
import com.aria.music.LocalDatabase
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.db.entities.FormatEntity
import com.aria.music.db.entities.Song
import com.aria.music.ui.component.LocalBottomSheetPageState
import com.aria.music.ui.component.shimmer.ShimmerHost
import com.aria.music.ui.component.shimmer.TextPlaceholder

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShowMediaInfo(videoId: String) {
  if (videoId.isBlank() || videoId.isEmpty()) return

  val windowInsets = WindowInsets.systemBars
  var info by remember { mutableStateOf<MediaInfo?>(null) }
  val database = LocalDatabase.current
  var song by remember { mutableStateOf<Song?>(null) }
  var currentFormat by remember { mutableStateOf<FormatEntity?>(null) }
  val playerConnection = LocalPlayerConnection.current
  val context = LocalContext.current
  val sheetState = LocalBottomSheetPageState.current
  val clipboardManager = LocalClipboard.current

  LaunchedEffect(Unit, videoId) { info = YouTube.getMediaInfo(videoId).getOrNull() }
  LaunchedEffect(Unit, videoId) { database.song(videoId).collect { song = it } }
  LaunchedEffect(Unit, videoId) { database.format(videoId).collect { currentFormat = it } }

  val shape = RoundedCornerShape(24.dp)
  val unknown = stringResource(R.string.unknown)
  val title = song?.title ?: info?.title ?: unknown
  val artist = song?.artists?.joinToString { it.name } ?: info?.author ?: unknown
  val link = "https://music.youtube.com/watch?v=$videoId"

  val rows = buildList {
    add("Source" to if (song?.song?.isLocal == true) "On this phone" else "YouTube Music")
    (song?.song?.albumName ?: song?.album?.title)?.let { add("Album" to it) }
    song?.song?.duration?.takeIf { it > 0 }?.let { add("Duration" to "%d:%02d".format(it / 60, it % 60)) }
    currentFormat?.let { f ->
      val codec = f.mimeType.substringAfter("/").substringBefore(";").replaceFirstChar { c -> c.uppercase() }
      add("Format" to "$codec, ${f.bitrate / 1000} kbps")
      f.codecs.takeIf { it.isNotBlank() }?.let { add("Codec" to it) }
      f.sampleRate?.let { add("Sample rate" to "$it Hz") }
      f.loudnessDb?.let { add("Loudness" to "%.1f dB".format(it)) }
      if (f.contentLength > 0) add("Size" to Formatter.formatShortFileSize(context, f.contentLength))
    }
    add("Downloaded" to if (song?.song?.dateDownload != null || song?.song?.isDownloaded == true) "Yes" else "No")
    info?.viewCount?.toInt()?.let { add("Views" to shortNumberFormatter(it)) }
    info?.like?.toInt()?.let { add("Likes" to shortNumberFormatter(it)) }
    add("Media ID" to (song?.id ?: videoId))
  }

  fun copy(label: String, value: String) {
    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
  }

  LazyColumn(
    state = rememberLazyListState(),
    modifier =
      Modifier.fillMaxSize()
        .padding(bottom = windowInsets.asPaddingValues().calculateBottomPadding())
        .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Song details",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(onClick = { sheetState.dismiss() }) { Text(stringResource(R.string.done)) }
      }
    }

    item {
      Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
          model = song?.thumbnailUrl ?: "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg",
          contentDescription = null,
          modifier = Modifier.size(84.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
          contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.width(16.dp))
        Column {
          Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2)
          Text(artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
      }
    }

    if (song != null || info != null) {
      item {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .glassCard(shape)
              .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
          rows.forEach { (label, value) ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { copy(label, value) }
                  .padding(vertical = 13.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(Modifier.width(16.dp))
              Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      item {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          val pill = RoundedCornerShape(50)
          Button(
            onClick = { copy("Link", link) },
            shape = pill,
            colors = glassSecondaryButtonColors(),
            modifier = Modifier.weight(1f).height(52.dp).glassIfOn(pill),
          ) { Text("Copy link", fontWeight = FontWeight.SemiBold) }
          Button(
            onClick = {
              context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))
                  .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
              )
            },
            shape = pill,
            colors = glassSecondaryButtonColors(),
            modifier = Modifier.weight(1f).height(52.dp).glassIfOn(pill),
          ) { Text("Open in YouTube", fontWeight = FontWeight.SemiBold) }
        }
      }

      item {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .glassCard(shape)
              .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.description),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (info == null) {
            Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
              com.aria.music.ui.component.AriaSpinner()
            }
          } else {
            Text(
              text = info?.description ?: stringResource(R.string.song_info_no_description),
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
    } else {
      item {
        Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
          ShimmerHost {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              TextPlaceholder()
              TextPlaceholder()
              TextPlaceholder()
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(24.dp)) }
  }
}

@Composable
fun InfoItem(label: String, value: String, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  Column(
    modifier =
      modifier.padding(end = 8.dp).clickable {
        val cm =
          context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
      },
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelMedium.copy(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.5.sp,
        ),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onBackground,
    )
  }
}

fun shortNumberFormatter(count: Int): String {
  return when {
    count < 1000 -> count.toString()
    count < 1_000_000 -> String.format("%.1fk", count / 1000.0)
    else -> String.format("%.1fM", count / 1_000_000.0)
  }
}
