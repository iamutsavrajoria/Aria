package com.aria.music.recognition

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.music.shazamkit.Shazam
import com.music.shazamkit.models.RecognitionStatus
import java.io.ByteArrayOutputStream
import java.nio.ByteOrder
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

object MusicRecognitionService {

  private const val RECORDING_SAMPLE_RATE = 44100
  private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
  private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT


  private val _recognitionStatus = MutableStateFlow<RecognitionStatus>(RecognitionStatus.Ready)
  val recognitionStatus: StateFlow<RecognitionStatus> = _recognitionStatus.asStateFlow()

  fun hasRecordPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
  }

  /** Seconds of listening after which a lookup is tried. Each one uses the latest audio. */
  private val ATTEMPT_AT_MS = longArrayOf(5000, 8000, 11000, 14000, 17000)

  /** Newest audio sent with each lookup; more than this stops helping and only slows the upload. */
  private const val WINDOW_MS = 12000L

  private const val QUIET_PEAK = 400

  private var appContext: Context? = null
  private var watchingNetwork = false
  private val pendingScope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob())

  private fun pendingFile() = appContext?.let { java.io.File(it.filesDir, "pending_recognition.pcm") }

  /** Keeps the newest audio when there was no connection, to be identified once back online. */
  private fun savePending(pcm: ByteArray) {
    runCatching { pendingFile()?.writeBytes(pcm) }
    watchNetwork()
  }

  private fun watchNetwork() {
    val ctx = appContext ?: return
    if (watchingNetwork) return
    watchingNetwork = true
    runCatching {
      val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
      cm.registerDefaultNetworkCallback(
        object : android.net.ConnectivityManager.NetworkCallback() {
          override fun onAvailable(network: android.net.Network) {
            pendingScope.launch { retryPending() }
          }
        },
      )
    }
  }

  /** Identifies a recording saved while offline. A found song is posted like a normal result. */
  private suspend fun retryPending() {
    val file = pendingFile()?.takeIf { it.exists() } ?: return
    val pcm = runCatching { file.readBytes() }.getOrNull() ?: return
    val result = runCatching { lookup(pcm) }
    when {
      result.getOrNull() != null -> {
        file.delete()
        _recognitionStatus.value = result.getOrNull()!!
      }
      (result.exceptionOrNull()?.message ?: "").contains("No match", ignoreCase = true) ->
        file.delete()
      else -> Unit // still no connection: keep the recording for the next time
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun recognize(context: Context): RecognitionStatus =
    withContext(Dispatchers.IO) {
      appContext = context.applicationContext
      if (!hasRecordPermission(context)) {
        return@withContext RecognitionStatus.Error("Microphone permission not granted")
      }

      _recognitionStatus.value = RecognitionStatus.Listening

      try {
        val final = listenAndMatch()
        _recognitionStatus.value = final
        final
      } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
      } catch (e: Exception) {
        _recognitionStatus.value = RecognitionStatus.Error(e.message ?: "Recognition failed")
        _recognitionStatus.value
      }
    }

  /**
   * Listens and tries a lookup every few seconds while the microphone stays open, so a clear song
   * is found after about five seconds, and a noisy one gets up to seventeen. The first match wins.
   */
  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @SuppressLint("MissingPermission")
  private suspend fun listenAndMatch(): RecognitionStatus = coroutineScope {
    val minBuffer = AudioRecord.getMinBufferSize(RECORDING_SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
    val bufferSize = maxOf(minBuffer, RECORDING_SAMPLE_RATE) // at least half a second of audio
    // UNPROCESSED keeps the phone's voice clean-up from damaging music; not every phone has it.
    val record =
      listOf(MediaRecorder.AudioSource.UNPROCESSED, MediaRecorder.AudioSource.MIC)
        .firstNotNullOfOrNull { source ->
          runCatching {
              AudioRecord(source, RECORDING_SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT, bufferSize)
            }
            .getOrNull()
            ?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: null
        }
        ?: return@coroutineScope RecognitionStatus.Error(
          "Couldn't open the microphone. Close other apps that use it and try again.",
        )

    val out = ByteArrayOutputStream()
    val buffer = ByteArray(bufferSize)
    val attempts = mutableListOf<Deferred<Result<RecognitionStatus.Success?>>>()
    var next = 0
    val start = System.currentTimeMillis()
    val windowBytes = (RECORDING_SAMPLE_RATE * 2 * WINDOW_MS / 1000).toInt()
    var peak = 0

    try {
      record.startRecording()
      while (isActive) {
        val elapsed = System.currentTimeMillis() - start
        if (elapsed >= ATTEMPT_AT_MS.last()) break
        val n = record.read(buffer, 0, bufferSize)
        if (n <= 0) continue
        out.write(buffer, 0, n)
        var i = 0
        while (i + 1 < n) {
          val v = kotlin.math.abs(((buffer[i + 1].toInt() shl 8) or (buffer[i].toInt() and 0xFF)).toShort().toInt())
          if (v > peak) peak = v
          i += 2
        }
        attempts
          .firstNotNullOfOrNull { d -> if (d.isCompleted) d.getCompleted().getOrNull() else null }
          ?.let { hit ->
            attempts.forEach { it.cancel() }
            return@coroutineScope hit
          }
        if (next < ATTEMPT_AT_MS.size && elapsed >= ATTEMPT_AT_MS[next]) {
          next++
          val all = out.toByteArray()
          val snapshot = if (all.size > windowBytes) all.copyOfRange(all.size - windowBytes, all.size) else all
          attempts += async { runCatching { lookup(snapshot) } }
        }
      }
    } finally {
      runCatching { record.stop() }
      record.release()
    }

    _recognitionStatus.value = RecognitionStatus.Processing
    var failure: Throwable? = null
    for (d in attempts) {
      val r = d.await()
      r.getOrNull()?.let { hit ->
        attempts.forEach { it.cancel() }
        return@coroutineScope hit
      }
      r.exceptionOrNull()?.let { e ->
        if (!(e.message ?: "").contains("No match", ignoreCase = true)) failure = e
      }
    }
    when {
      peak < QUIET_PEAK ->
        RecognitionStatus.NoMatch(
          "Couldn't hear much. Hold the phone closer to the speaker and turn the volume up.",
        )
      failure != null -> {
        val all = out.toByteArray()
        savePending(if (all.size > windowBytes) all.copyOfRange(all.size - windowBytes, all.size) else all)
        RecognitionStatus.Error(
          "Couldn't reach the recognition service. This recording is saved and will be identified when you're back online.",
        )
      }
      else -> RecognitionStatus.NoMatch("No match found. Try again closer to the music, with less background noise.")
    }
  }

  /** One lookup: null when Shazam has no match; throws on errors. */
  private suspend fun lookup(pcm: ByteArray): RecognitionStatus.Success? {
    val resampled =
      AudioResampler.resample(
          DecodedAudio(pcm, 1, RECORDING_SAMPLE_RATE, AUDIO_FORMAT),
          VibraSignature.REQUIRED_SAMPLE_RATE,
        )
        .getOrElse { throw Exception("Failed to resample audio: ${it.message}") }
    check(resampled.data.isNotEmpty() && resampled.data.size % 2 == 0) { "Invalid audio" }
    val signature = VibraSignature.fromI16(resampled.data)
    val ms = (resampled.data.size / 2) * 1000L / VibraSignature.REQUIRED_SAMPLE_RATE
    val result = Shazam.recognize(signature, ms)
    val hit = result.getOrNull() ?: run {
      val e = result.exceptionOrNull()
      if ((e?.message ?: "").contains("No match", ignoreCase = true)) return null
      throw e ?: Exception("Recognition failed")
    }
    return RecognitionStatus.Success(hit)
  }

  fun reset() {
    _recognitionStatus.value = RecognitionStatus.Ready
  }
}
