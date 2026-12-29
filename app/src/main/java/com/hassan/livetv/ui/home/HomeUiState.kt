package com.hassan.livetv.ui.home

import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.data.model.ChannelCategory

data class HomeUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val channels: List<Channel> = emptyList(),
    val filteredChannels: List<Channel> = emptyList(),
    val selectedCategory: ChannelCategory = ChannelCategory.ALL,
    val favoriteIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val lastChannelId: String? = null,
    val error: String? = null,
    val refreshError: String? = null,
    val totalWatchTimeMs: Long = 0L,
    val autoPlayChannelId: String? = null,
)
