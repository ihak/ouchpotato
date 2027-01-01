package com.hassan.livetv.core.playback

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLivePlaybackSpeedControl
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.MediaLoadData
import com.hassan.livetv.data.model.Channel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlaybackController(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _qosStats = MutableStateFlow(QosStats())
    val qosStats: StateFlow<QosStats> = _qosStats.asStateFlow()

    private val _seekState = MutableStateFlow(SeekState())
    val seekState: StateFlow<SeekState> = _seekState.asStateFlow()

    private var retryJob: Job? = null
    private var bufferPollJob: Job? = null
    private var retryCount = 0
    private val retryDelaysMs = listOf(2_000L, 5_000L, 10_000L)
    private var hasStartedPlaying = false

    var player: ExoPlayer? = null
        private set

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    if (hasStartedPlaying) {
                        _qosStats.update { it.copy(stallCount = it.stallCount + 1) }
                    }
                    _state.value = PlaybackState.Buffering
                    stopBufferPolling()
                }
                Player.STATE_READY -> {
                    retryCount = 0
                    hasStartedPlaying = true
                    _state.value = if (player?.isPlaying == true) PlaybackState.Playing else PlaybackState.Paused
                    startBufferPolling()
                }
                Player.STATE_ENDED -> {
                    _state.value = PlaybackState.Ended
                    stopBufferPolling()
                }
                Player.STATE_IDLE -> stopBufferPolling()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (_state.value is PlaybackState.Playing || _state.value is PlaybackState.Paused) {
                _state.value = if (isPlaying) PlaybackState.Playing else PlaybackState.Paused
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            stopBufferPolling()
            val errorState = PlayerErrorMapper.map(error)
            if (errorState.retryable && retryCount < retryDelaysMs.size) {
                scheduleRetry()
            } else {
                retryCount = 0
                _state.value = errorState
            }
        }
    }

    private val analyticsListener = object : AnalyticsListener {
        override fun onVideoSizeChanged(eventTime: AnalyticsListener.EventTime, videoSize: VideoSize) {
            _qosStats.update { it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height) }
        }

        override fun onDownstreamFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            mediaLoadData: MediaLoadData,
        ) {
            val format = mediaLoadData.trackFormat ?: return
            val kbps = (format.bitrate / 1000).coerceAtLeast(0)
            when (mediaLoadData.trackType) {
                C.TRACK_TYPE_VIDEO -> _qosStats.update { it.copy(videoBitrateKbps = kbps) }
                C.TRACK_TYPE_AUDIO -> _qosStats.update { it.copy(audioBitrateKbps = kbps) }
            }
        }

        override fun onDroppedVideoFrames(
            eventTime: AnalyticsListener.EventTime,
            droppedFrames: Int,
            elapsedMs: Long,
        ) {
            _qosStats.update { it.copy(droppedFrames = it.droppedFrames + droppedFrames) }
        }

        override fun onBandwidthEstimate(
            eventTime: AnalyticsListener.EventTime,
            elapsedMs: Int,
            bytesTransferred: Long,
            bitrateEstimate: Long,
        ) {
            _qosStats.update { it.copy(bandwidthKbps = bitrateEstimate / 1000) }
        }
    }

    fun initialize() {
        if (player != null) return
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(5_000, 120_000, 2_000, 5_000)
            .setBackBuffer(120_000, true)
            .build()

        val liveSpeedControl = DefaultLivePlaybackSpeedControl.Builder()
            .setFallbackMaxPlaybackSpeed(1f)
            .build()

        player = ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setLivePlaybackSpeedControl(liveSpeedControl)
            .build()
            .also {
                it.addListener(listener)
                it.addAnalyticsListener(analyticsListener)
            }
    }

    fun play(channel: Channel) {
        retryJob?.cancel()
        stopBufferPolling()
        retryCount = 0
        hasStartedPlaying = false
        _qosStats.value = QosStats()
        _seekState.value = SeekState()
        val exo = player ?: return
        _state.value = PlaybackState.Connecting
        exo.stop()
        exo.setMediaItem(MediaItem.fromUri(channel.streamUrl))
        exo.prepare()
        exo.playWhenReady = true
    }

    fun seekBy(deltaMs: Long) {
        val exo = player ?: return
        val duration = exo.duration.takeIf { it != C.TIME_UNSET } ?: return
        val newPos = (exo.currentPosition + deltaMs).coerceIn(0L, duration)
        exo.seekTo(newPos)
    }

    fun seekToLive() {
        val exo = player ?: return
        val duration = exo.duration.takeIf { it != C.TIME_UNSET }
        if (duration != null) exo.seekTo(duration) else exo.seekToDefaultPosition()
    }

    fun togglePlayPause() {
        val exo = player ?: return
        if (exo.isPlaying) exo.pause() else exo.play()
    }

    fun pause() {
        player?.pause()
    }

    fun resume() {
        val exo = player ?: return
        exo.stop()
        exo.prepare()
        exo.playWhenReady = true
    }

    fun release() {
        retryJob?.cancel()
        stopBufferPolling()
        player?.removeListener(listener)
        player?.removeAnalyticsListener(analyticsListener)
        player?.release()
        player = null
        _state.value = PlaybackState.Idle
    }

    private fun startBufferPolling() {
        stopBufferPolling()
        bufferPollJob = scope.launch {
            while (true) {
                delay(500)
                val exo = player ?: break
                val buffer = (exo.bufferedPosition - exo.currentPosition).coerceAtLeast(0L)
                val currentPos = exo.currentPosition.coerceAtLeast(0L)
                val duration = exo.duration.let { if (it == C.TIME_UNSET) 0L else it }
                // Prefer position-based offset (reliable for sliding-window HLS).
                // Fall back to currentLiveOffset only when duration is unknown.
                val liveOffset = if (duration > 0L)
                    (duration - currentPos).coerceAtLeast(0L)
                else
                    exo.currentLiveOffset.let { if (it == C.TIME_UNSET) 0L else it.coerceAtLeast(0L) }
                _qosStats.update { it.copy(bufferMs = buffer) }
                _seekState.update { SeekState(currentPos, duration, liveOffset) }
            }
        }
    }

    private fun stopBufferPolling() {
        bufferPollJob?.cancel()
        bufferPollJob = null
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
}
