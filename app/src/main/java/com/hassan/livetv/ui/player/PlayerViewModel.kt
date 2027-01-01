package com.hassan.livetv.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hassan.livetv.core.playback.PlaybackController
import com.hassan.livetv.core.playback.PlaybackState
import com.hassan.livetv.data.local.ChannelCache
import com.hassan.livetv.data.local.PreferencesDataSource
import com.hassan.livetv.data.local.WatchTimeStore
import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.data.repository.PreferencesRepositoryImpl
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    val playbackController = PlaybackController(app, viewModelScope)
    private val prefsRepo = PreferencesRepositoryImpl(PreferencesDataSource(app))
    private val cache = ChannelCache(app)
    private val watchTimeStore = WatchTimeStore(app)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var overlayDismissJob: Job? = null
    private var playbackStartMs: Long? = null
    private var currentFavoriteIds: Set<String> = emptySet()

    init {
        playbackController.initialize()
        viewModelScope.launch {
            playbackController.state.collectLatest { state ->
                _uiState.update { it.copy(playbackState = state) }
                when (state) {
                    is PlaybackState.Playing -> {
                        if (playbackStartMs == null) playbackStartMs = System.currentTimeMillis()
                        scheduleOverlayDismiss()
                    }
                    is PlaybackState.Paused,
                    is PlaybackState.Idle,
                    is PlaybackState.Ended,
                    is PlaybackState.Error -> saveWatchTime()
                    else -> Unit
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.favoriteIds.collectLatest { favIds ->
                currentFavoriteIds = favIds
                _uiState.update { it.copy(isFavorite = it.channel?.id in favIds) }
            }
        }
        viewModelScope.launch {
            playbackController.qosStats.collectLatest { stats ->
                _uiState.update { it.copy(qosStats = stats) }
            }
        }
        viewModelScope.launch {
            playbackController.seekState.collectLatest { seek ->
                _uiState.update { it.copy(seekState = seek) }
            }
        }
    }

    fun loadAndPlay(channelId: String) {
        viewModelScope.launch {
            val allChannels = cache.load() ?: return@launch
            val channel = allChannels.find { it.id == channelId } ?: return@launch
            _uiState.update {
                it.copy(
                    channel = channel,
                    channels = allChannels,
                    isFavorite = channelId in currentFavoriteIds,
                )
            }
            playbackController.play(channel)
        }
    }

    private fun saveWatchTime() {
        val start = playbackStartMs ?: return
        val channelId = _uiState.value.channel?.id ?: return
        playbackStartMs = null
        val elapsed = System.currentTimeMillis() - start
        viewModelScope.launch { watchTimeStore.addTime(channelId, elapsed) }
    }

    fun switchToChannel(channel: Channel) {
        saveWatchTime()
        playbackController.cancelRetries()
        _uiState.update { it.copy(channel = channel, isFavorite = channel.id in currentFavoriteIds) }
        playbackController.play(channel)
        viewModelScope.launch {
            prefsRepo.setLastChannel(channel.id)
        }
    }

    fun nextChannel() {
        val state = _uiState.value
        val list = state.channels
        val current = state.channel ?: return
        val idx = list.indexOfFirst { it.id == current.id }
        if (idx < 0) return
        val next = list.getOrNull((idx + 1) % list.size) ?: return
        switchToChannel(next)
    }

    fun previousChannel() {
        val state = _uiState.value
        val list = state.channels
        val current = state.channel ?: return
        val idx = list.indexOfFirst { it.id == current.id }
        if (idx < 0) return
        val prev = list.getOrNull((idx - 1 + list.size) % list.size) ?: return
        switchToChannel(prev)
    }

    fun toggleFavorite() {
        val channelId = _uiState.value.channel?.id ?: return
        viewModelScope.launch {
            if (_uiState.value.isFavorite) prefsRepo.removeFavorite(channelId)
            else prefsRepo.addFavorite(channelId)
        }
    }

    fun togglePlayPause() {
        playbackController.togglePlayPause()
    }

    fun toggleInfo() {
        _uiState.update { it.copy(infoVisible = !it.infoVisible) }
    }

    fun seekBy(deltaMs: Long) {
        playbackController.seekBy(deltaMs)
        showOverlay()
    }

    fun seekToLive() {
        playbackController.seekToLive()
    }

    fun showOverlay() {
        _uiState.update { it.copy(overlayVisible = true) }
        scheduleOverlayDismiss()
    }

    fun hideOverlay() {
        overlayDismissJob?.cancel()
        _uiState.update { it.copy(overlayVisible = false) }
    }

    fun showQuickSwitch() {
        _uiState.update { it.copy(quickSwitchVisible = true, overlayVisible = true) }
        overlayDismissJob?.cancel()
    }

    fun hideQuickSwitch() {
        _uiState.update { it.copy(quickSwitchVisible = false) }
        scheduleOverlayDismiss()
    }

    private fun scheduleOverlayDismiss() {
        overlayDismissJob?.cancel()
        overlayDismissJob = viewModelScope.launch {
            delay(5_000)
            _uiState.update { it.copy(overlayVisible = false, quickSwitchVisible = false) }
        }
    }

    override fun onCleared() {
        saveWatchTime()
        playbackController.release()
        super.onCleared()
    }
}
