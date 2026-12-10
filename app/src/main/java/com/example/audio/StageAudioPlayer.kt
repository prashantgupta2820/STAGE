package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val activePostId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

object BundledAudioCatalog {
    data class Stem(val key: String, val label: String, val durationSec: Long, val rawResId: Int)

    val stems = listOf(
        Stem("campus_nocturne", "Campus Nocturne (Rhodes)", 10L, R.raw.track_campus_nocturne),
        Stem("courtyard_echoes", "Courtyard Echoes (Acoustic)", 9L, R.raw.track_courtyard_echoes)
    )

    fun resolveRawRes(trackKey: String): Int? =
        stems.firstOrNull { it.key == trackKey }?.rawResId
}

class StageAudioPlayer(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun toggleTrack(postId: String, trackKey: String) {
        val current = _state.value
        if (current.activePostId == postId && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }
        startTrack(postId, trackKey)
    }

    private fun startTrack(postId: String, trackKey: String) {
        stopInternal()
        try {
            val player = when {
                trackKey.startsWith("content://") -> {
                    MediaPlayer.create(appContext, Uri.parse(trackKey))
                }
                else -> {
                    val rawId = BundledAudioCatalog.resolveRawRes(trackKey) ?: R.raw.track_campus_nocturne
                    MediaPlayer.create(appContext, rawId)
                }
            }
            if (player == null) {
                Log.w("StageAudioPlayer", "Unable to initialize MediaPlayer for $trackKey")
                return
            }
            mediaPlayer = player
            player.setOnCompletionListener {
                tickerJob?.cancel()
                _state.value = AudioPlaybackState(activePostId = null, isPlaying = false, positionMs = 0, durationMs = 0)
                stopInternal()
            }
            player.start()
            _state.value = AudioPlaybackState(
                activePostId = postId,
                isPlaying = true,
                positionMs = 0,
                durationMs = player.duration.coerceAtLeast(1000)
            )
            startTicker()
        } catch (e: Exception) {
            Log.e("StageAudioPlayer", "Playback failed for $trackKey", e)
            stopInternal()
        }
    }

    private fun pause() {
        mediaPlayer?.let {
            if (it.isPlaying) it.pause()
            _state.value = _state.value.copy(isPlaying = false, positionMs = it.currentPosition)
        }
        tickerJob?.cancel()
    }

    private fun resume() {
        mediaPlayer?.let {
            it.start()
            _state.value = _state.value.copy(isPlaying = true)
            startTicker()
        }
    }

    fun seekToFraction(postId: String, fraction: Float) {
        val current = _state.value
        if (current.activePostId != postId) return
        val player = mediaPlayer ?: return
        val targetMs = (fraction.coerceIn(0f, 1f) * current.durationMs).toInt()
        player.seekTo(targetMs)
        _state.value = current.copy(positionMs = targetMs)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = player.currentPosition,
                        durationMs = player.duration.coerceAtLeast(1000)
                    )
                }
                delay(120L)
            }
        }
    }

    private fun stopInternal() {
        tickerJob?.cancel()
        tickerJob = null
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    fun release() {
        stopInternal()
        _state.value = AudioPlaybackState()
        scope.cancel()
    }
}
