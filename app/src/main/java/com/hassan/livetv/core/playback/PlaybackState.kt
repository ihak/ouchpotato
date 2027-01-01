package com.hassan.livetv.core.playback

sealed interface PlaybackState {
    data object Idle : PlaybackState
    data object Connecting : PlaybackState
    data object Buffering : PlaybackState
    data object Playing : PlaybackState
    data object Paused : PlaybackState
    data object Reconnecting : PlaybackState
    data object Ended : PlaybackState

    data class Error(
        val message: String,
        val retryable: Boolean,
    ) : PlaybackState
}
