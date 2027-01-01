package com.hassan.livetv.ui.movieplayer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hassan.livetv.core.playback.PlaybackController
import com.hassan.livetv.core.playback.PlaybackState
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.data.model.ChannelCategory
import com.hassan.livetv.core.network.NetworkConfig
import com.hassan.livetv.data.repository.MovieRepository
import com.hassan.livetv.ui.player.PlayerUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MoviePlayerViewModel(app: Application) : AndroidViewModel(app) {

    val playbackController = PlaybackController(app, viewModelScope)
    private val repository = MovieRepository()

    private val _uiState = MutableStateFlow(MoviePlayerUiState())
    val uiState: StateFlow<MoviePlayerUiState> = _uiState.asStateFlow()

    private var loadedVideoId: String? = null
    private var overlayDismissJob: Job? = null

    init {
        playbackController.initialize()
        viewModelScope.launch {
            playbackController.state.collectLatest { state ->
                updatePlayer { it.copy(playbackState = state) }
                when (state) {
                    is PlaybackState.Playing -> {
                        _uiState.update { it.copy(isEnded = false) }
                        scheduleOverlayDismiss()
                    }
                    is PlaybackState.Ended -> {
                        overlayDismissJob?.cancel()
                        _uiState.update { it.copy(isEnded = true) }
                        updatePlayer { it.copy(overlayVisible = true) }
                    }
                    else -> Unit
                }
            }
        }
        viewModelScope.launch {
            playbackController.qosStats.collectLatest { stats ->
                updatePlayer { it.copy(qosStats = stats) }
            }
        }
        viewModelScope.launch {
            playbackController.seekState.collectLatest { seek ->
                updatePlayer { it.copy(seekState = seek) }
            }
        }
    }

    fun loadAndPlay(videoId: String) {
        if (loadedVideoId == videoId) return
        loadedVideoId = videoId
        viewModelScope.launch {
            _uiState.update { it.copy(streamError = null) }
            repository.sendHeartbeat("${NetworkConfig.MOVIE_BASE_URL}/$videoId")
            when (val result = repository.resolveStreamUrl(videoId, "${NetworkConfig.MOVIE_BASE_URL}/$videoId")) {
                is Result.Success -> {
                    val streamUrl = result.data
                    _uiState.update { it.copy(streamUrl = streamUrl) }
                    playbackController.play(
                        Channel(
                            id = videoId,
                            name = videoId,
                            displayName = videoId,
                            logoUrl = null,
                            pageUrl = "",
                            streamUrl = streamUrl,
                            category = ChannelCategory.OTHER,
                            sortOrder = 0,
                        )
                    )
                }
                is Result.Error -> _uiState.update { it.copy(streamError = result.message) }
                is Result.Loading -> Unit
            }
        }
    }

    fun replay() {
        val id = loadedVideoId ?: return
        loadedVideoId = null
        _uiState.update { it.copy(isEnded = false) }
        loadAndPlay(id)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun seekBy(deltaMs: Long) {
        playbackController.seekBy(deltaMs)
        showOverlay()
    }

    fun showOverlay() {
        updatePlayer { it.copy(overlayVisible = true) }
        scheduleOverlayDismiss()
    }

    fun hideOverlay() {
        overlayDismissJob?.cancel()
        updatePlayer { it.copy(overlayVisible = false) }
    }

    fun toggleInfo() = updatePlayer { it.copy(infoVisible = !it.infoVisible) }

    private fun updatePlayer(transform: (PlayerUiState) -> PlayerUiState) {
        _uiState.update { it.copy(playerState = transform(it.playerState)) }
    }

    private fun scheduleOverlayDismiss() {
        overlayDismissJob?.cancel()
        overlayDismissJob = viewModelScope.launch {
            delay(5_000)
            updatePlayer { it.copy(overlayVisible = false) }
        }
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }
}
