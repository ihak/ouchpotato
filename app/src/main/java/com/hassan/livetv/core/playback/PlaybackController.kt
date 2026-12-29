package com.hassan.livetv.core.playback

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import com.hassan.livetv.data.model.Channel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlaybackController(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var retryJob: Job? = null
    private var retryCount = 0
    private val retryDelaysMs = listOf(2_000L, 5_000L, 10_000L)
    private var pausedAtMs = 0L

    var player: ExoPlayer? = null
        private set

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.value = PlaybackState.Buffering
                Player.STATE_READY -> {
                    retryCount = 0
                    _state.value = if (player?.isPlaying == true) {
                        PlaybackState.Playing
                    } else {
                        PlaybackState.Paused
                    }
                }
                Player.STATE_ENDED -> _state.value = PlaybackState.Idle
                Player.STATE_IDLE -> { /* handled via onPlayerError */ }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (_state.value is PlaybackState.Playing || _state.value is PlaybackState.Paused) {
                _state.value = if (isPlaying) PlaybackState.Playing else PlaybackState.Paused
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            val errorState = PlayerErrorMapper.map(error)
            if (errorState.retryable && retryCount < retryDelaysMs.size) {
                scheduleRetry()
            } else {
                retryCount = 0
                _state.value = errorState
            }
        }
    }

    fun initialize() {
        if (player != null) return
        // Tuned for live HLS: smaller buffers reduce initial stall time.
        // Default maxBufferMs is 50s which is excessive for 10s MPEG-TS segments.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs             */ 5_000,
                /* maxBufferMs             */ 15_000,
                /* bufferForPlaybackMs     */ 2_000,
                /* bufferForPlaybackAfterRebufferMs */ 5_000,
            )
            .build()

        player = ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build()
            .also { it.addListener(listener) }
    }

    fun play(channel: Channel) {
        retryJob?.cancel()
        retryCount = 0
        val exo = player ?: return
        _state.value = PlaybackState.Connecting
        exo.stop()
        exo.setMediaItem(MediaItem.fromUri(channel.streamUrl))
        exo.prepare()
        exo.playWhenReady = true
    }

    fun togglePlayPause() {
        val exo = player ?: return
        if (exo.isPlaying) exo.pause() else exo.play()
    }

    fun pause() {
        pausedAtMs = System.currentTimeMillis()
        player?.pause()
    }

    fun resume() {
        val exo = player ?: return
        val pausedMs = if (pausedAtMs > 0L) System.currentTimeMillis() - pausedAtMs else 0L
        pausedAtMs = 0L
        if (pausedMs > LIVE_BUFFER_MAX_MS) {
            // Buffer has expired — reconnect at the live edge instead of unpausing stale data
            exo.prepare()
        }
        exo.play()
    }

    fun release() {
        retryJob?.cancel()
        player?.removeListener(listener)
        player?.release()
        player = null
        _state.value = PlaybackState.Idle
    }

    private fun scheduleRetry() {
        val delayMs = retryDelaysMs.getOrNull(retryCount) ?: return
        retryCount++
        _state.value = PlaybackState.Reconnecting
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(delayMs)
            player?.prepare()
            player?.playWhenReady = true
        }
    }

    fun cancelRetries() {
        retryJob?.cancel()
        retryCount = 0
    }

    companion object {
        private const val LIVE_BUFFER_MAX_MS = 15_000L
    }
}
