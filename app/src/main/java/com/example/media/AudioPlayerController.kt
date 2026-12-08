package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlaybackState(
  val activeId: String? = null,
  val activeTitle: String = "",
  val isPlaying: Boolean = false,
  val isPreparing: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val errorMessage: String? = null,
)

class AudioPlayerController(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null

  private val _state = MutableStateFlow(AudioPlaybackState())
  val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

  fun playOrToggle(id: String, title: String, source: String) {
    val current = _state.value
    if (current.activeId == id && mediaPlayer != null) {
      if (current.isPlaying) {
        mediaPlayer?.pause()
        _state.value = current.copy(isPlaying = false, errorMessage = null)
      } else {
        mediaPlayer?.start()
        _state.value = current.copy(isPlaying = true, errorMessage = null)
        startProgressUpdates()
      }
      return
    }

    release()
    _state.value = AudioPlaybackState(
      activeId = id,
      activeTitle = title,
      isPreparing = true,
    )

    try {
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        )
        when {
          source.startsWith("content://") -> setDataSource(context, Uri.parse(source))
          source.startsWith("/") && File(source).exists() -> setDataSource(source)
          else -> setDataSource(source)
        }
        setOnPreparedListener { mp ->
          mp.start()
          _state.value = _state.value.copy(
            isPreparing = false,
            isPlaying = true,
            durationMs = mp.duration.toLong().coerceAtLeast(0L),
            positionMs = 0L,
            errorMessage = null,
          )
          startProgressUpdates()
        }
        setOnCompletionListener {
          _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = _state.value.durationMs,
          )
          progressJob?.cancel()
        }
        setOnErrorListener { _, _, _ ->
          _state.value = _state.value.copy(
            isPreparing = false,
            isPlaying = false,
            errorMessage = "Unable to play this audio source.",
          )
          true
        }
        prepareAsync()
      }
      mediaPlayer = player
    } catch (e: Exception) {
      _state.value = AudioPlaybackState(
        activeId = id,
        activeTitle = title,
        errorMessage = e.localizedMessage ?: "Unable to open audio",
      )
    }
  }

  fun seekTo(positionMs: Long) {
    val player = mediaPlayer ?: return
    val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L)).toInt()
    runCatching {
      player.seekTo(clamped)
      _state.value = _state.value.copy(positionMs = clamped.toLong())
    }
  }

  fun stop() {
    release()
    _state.value = AudioPlaybackState()
  }

  private fun startProgressUpdates() {
    progressJob?.cancel()
    progressJob = scope.launch(Dispatchers.Main) {
      while (isActive && mediaPlayer != null && _state.value.isPlaying) {
        val pos = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
        _state.value = _state.value.copy(positionMs = pos)
        delay(400L)
      }
    }
  }

  fun release() {
    progressJob?.cancel()
    progressJob = null
    runCatching {
      mediaPlayer?.stop()
    }
    runCatching {
      mediaPlayer?.release()
    }
    mediaPlayer = null
  }
}
