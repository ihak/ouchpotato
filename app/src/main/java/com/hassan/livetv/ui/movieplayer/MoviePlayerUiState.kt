package com.hassan.livetv.ui.movieplayer

import com.hassan.livetv.ui.player.PlayerUiState

data class MoviePlayerUiState(
    val playerState: PlayerUiState = PlayerUiState(isLive = false, overlayVisible = true),
    val streamUrl: String? = null,
    val streamError: String? = null,
    val isEnded: Boolean = false,
)
