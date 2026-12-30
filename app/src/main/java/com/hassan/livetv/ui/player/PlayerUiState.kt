package com.hassan.livetv.ui.player

import com.hassan.livetv.core.playback.PlaybackState
import com.hassan.livetv.core.playback.QosStats
import com.hassan.livetv.core.playback.SeekState
import com.hassan.livetv.data.model.Channel

data class PlayerUiState(
    val channel: Channel? = null,
    val channels: List<Channel> = emptyList(),
    val playbackState: PlaybackState = PlaybackState.Idle,
    val isFavorite: Boolean = false,
    val overlayVisible: Boolean = true,
    val quickSwitchVisible: Boolean = false,
    val qosStats: QosStats = QosStats(),
    val infoVisible: Boolean = false,
    val seekState: SeekState = SeekState(),
    val isLive: Boolean = true,
)
