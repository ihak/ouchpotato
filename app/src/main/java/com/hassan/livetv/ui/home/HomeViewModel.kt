package com.hassan.livetv.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.local.ChannelCache
import com.hassan.livetv.data.local.PreferencesDataSource
import com.hassan.livetv.data.local.WatchTimeStore
import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.data.model.ChannelCategory
import com.hassan.livetv.data.remote.ChannelRemoteDataSource
import com.hassan.livetv.data.repository.ChannelRepositoryImpl
import com.hassan.livetv.data.repository.PreferencesRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val channelRepo = ChannelRepositoryImpl(
        remoteDataSource = ChannelRemoteDataSource(),
        cache = ChannelCache(app),
    )
    private val prefsRepo = PreferencesRepositoryImpl(PreferencesDataSource(app))
    private val watchTimeStore = WatchTimeStore(app)

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var autoPlayFired = false

    init {
        viewModelScope.launch {
            channelRepo.loadCached()
        }
        viewModelScope.launch {
            _uiState.update { it.copy(totalWatchTimeMs = watchTimeStore.totalMs()) }
        }
        viewModelScope.launch {
            combine(
                channelRepo.channels,
                prefsRepo.favoriteIds,
                prefsRepo.lastChannelId,
                prefsRepo.autoPlayLastChannel,
            ) { channels, favIds, lastId, autoPlay ->
                arrayOf<Any?>(channels, favIds, lastId, autoPlay)
            }.collectLatest { arr ->
                @Suppress("UNCHECKED_CAST")
                val channels = arr[0] as List<Channel>
                val favIds = arr[1] as Set<String>
                val lastId = arr[2] as String?
                val autoPlay = arr[3] as Boolean
                val current = _uiState.value
                val filtered = applyFilter(channels, favIds, current.selectedCategory, current.searchQuery)
                val autoPlayChannelId = if (autoPlay && !autoPlayFired && channels.isNotEmpty() && lastId != null) {
                    autoPlayFired = true
                    lastId
                } else null
                _uiState.update {
                    it.copy(
                        isLoading = channels.isEmpty() && it.isLoading,
                        channels = channels,
                        filteredChannels = filtered,
                        favoriteIds = favIds,
                        lastChannelId = lastId,
                        error = if (channels.isEmpty() && !it.isLoading) it.error else null,
                        autoPlayChannelId = autoPlayChannelId ?: it.autoPlayChannelId,
                    )
                }
            }
        }
        viewModelScope.launch {
            if (!ChannelCache(getApplication()).exists()) {
                refresh()
            } else {
                _uiState.update { it.copy(isLoading = false) }
                refreshInBackground()
            }
        }
    }

    fun selectCategory(category: ChannelCategory) {
        viewModelScope.launch {
            prefsRepo.setLastCategory(category.name)
        }
        _uiState.update { state ->
            state.copy(
                selectedCategory = category,
                filteredChannels = applyFilter(state.channels, state.favoriteIds, category, state.searchQuery),
            )
        }
    }

    fun search(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredChannels = applyFilter(state.channels, state.favoriteIds, state.selectedCategory, query),
            )
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, refreshError = null) }
            when (val result = channelRepo.refresh()) {
                is Result.Error -> _uiState.update {
                    it.copy(isRefreshing = false, refreshError = result.message)
                }
                else -> _uiState.update { it.copy(isRefreshing = false) }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun consumeAutoPlay() {
        _uiState.update { it.copy(autoPlayChannelId = null) }
    }

    fun refreshWatchTime() {
        viewModelScope.launch {
            _uiState.update { it.copy(totalWatchTimeMs = watchTimeStore.totalMs()) }
        }
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            if (channelId in _uiState.value.favoriteIds) {
                prefsRepo.removeFavorite(channelId)
            } else {
                prefsRepo.addFavorite(channelId)
            }
        }
    }

    private fun refreshInBackground() {
        viewModelScope.launch {
            channelRepo.refresh()
        }
    }

    private fun applyFilter(
        channels: List<Channel>,
        favoriteIds: Set<String>,
        category: ChannelCategory,
        query: String,
    ): List<Channel> {
        val byCategory = when (category) {
            ChannelCategory.ALL -> channels
            ChannelCategory.FAVORITES -> channels.filter { it.id in favoriteIds }
            else -> channels.filter { it.category == category }
        }
        return if (query.isBlank()) byCategory
        else byCategory.filter { it.displayName.contains(query, ignoreCase = true) }
    }
}
