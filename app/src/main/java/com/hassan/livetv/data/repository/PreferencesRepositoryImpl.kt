package com.hassan.livetv.data.repository

import com.hassan.livetv.data.local.PreferencesDataSource
import com.hassan.livetv.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow

class PreferencesRepositoryImpl(
    private val dataSource: PreferencesDataSource,
) : PreferencesRepository {

    override val favoriteIds: Flow<Set<String>> = dataSource.favoriteIds
    override val lastChannelId: Flow<String?> = dataSource.lastChannelId
    override val lastWatchedAt: Flow<Long?> = dataSource.lastWatchedAt
    override val lastCategory: Flow<String?> = dataSource.lastCategory
    override val autoPlayLastChannel: Flow<Boolean> = dataSource.autoPlayLastChannel
    override val autoReconnect: Flow<Boolean> = dataSource.autoReconnect

    override suspend fun addFavorite(channelId: String) = dataSource.addFavorite(channelId)
    override suspend fun removeFavorite(channelId: String) = dataSource.removeFavorite(channelId)
    override suspend fun setLastChannel(channelId: String) = dataSource.setLastChannel(channelId)
    override suspend fun setLastCategory(category: String) = dataSource.setLastCategory(category)
    override suspend fun setAutoPlay(enabled: Boolean) = dataSource.setAutoPlay(enabled)
    override suspend fun setAutoReconnect(enabled: Boolean) = dataSource.setAutoReconnect(enabled)
}
