package com.aria.music.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.aria.music.LocalDatabase
import com.aria.music.LocalDownloadUtil
import com.aria.music.R
import com.aria.music.models.MediaMetadata
import com.aria.music.playback.ExoDownloadService

/** Download state of the current song plus a toggle that starts or removes the download. */
class PlayerDownloadToggle(val state: Int?, val toggle: () -> Unit) {
  val isDownloaded get() = state == Download.STATE_COMPLETED
  val isDownloading get() = state == Download.STATE_QUEUED || state == Download.STATE_DOWNLOADING
  val icon get() = if (isDownloaded) R.drawable.offline else R.drawable.download
}

@Composable
fun rememberPlayerDownloadToggle(mediaMetadata: MediaMetadata?): PlayerDownloadToggle {
  val context = LocalContext.current
  val database = LocalDatabase.current
  val download by
    LocalDownloadUtil.current.getDownload(mediaMetadata?.id ?: "").collectAsState(initial = null)
  return PlayerDownloadToggle(download?.state) {
    val meta = mediaMetadata ?: return@PlayerDownloadToggle
    when (download?.state) {
      Download.STATE_COMPLETED,
      Download.STATE_QUEUED,
      Download.STATE_DOWNLOADING ->
        DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, meta.id, false)
      else -> {
        database.transaction { insert(meta) }
        val request =
          DownloadRequest.Builder(meta.id, meta.id.toUri())
            .setCustomCacheKey(meta.id)
            .setData(meta.title.toByteArray())
            .build()
        DownloadService.sendAddDownload(context, ExoDownloadService::class.java, request, false)
      }
    }
  }
}
