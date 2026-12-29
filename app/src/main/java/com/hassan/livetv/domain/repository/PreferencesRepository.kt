package com.hassan.livetv.domain.repository

import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val favoriteIds: Flow<Set<String>>
    val lastChannelId: Flow<String?>
    val lastWatchedAt: Flow<Long?>
    val lastCategory: Flow<String?>
    val autoPlayLastChannel: Flow<Boolean>
    val autoReconnect: Flow<Boolean>
    suspend fun addFavorite(channelId: String)
    suspend fun removeFavorite(channelId: String)
    suspend fun setLastChannel(channelId: String)
    suspend fun setLastCategory(category: String)
    suspend fun setAutoPlay(enabled: Boolean)
    suspend fun setAutoReconnect(enabled: Boolean)
}
