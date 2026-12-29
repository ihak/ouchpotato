package com.hassan.livetv.data.repository

import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.local.ChannelCache
import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.data.remote.ChannelRemoteDataSource
import com.hassan.livetv.domain.repository.ChannelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ChannelRepositoryImpl(
    private val remoteDataSource: ChannelRemoteDataSource,
    private val cache: ChannelCache,
) : ChannelRepository {

    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    override val channels: Flow<List<Channel>> = _channels.asStateFlow()

    suspend fun loadCached() {
        val cached = cache.load()
        if (!cached.isNullOrEmpty()) {
            _channels.value = cached
        }
    }

    override suspend fun refresh(): Result<List<Channel>> {
        val result = remoteDataSource.fetchChannels()
        if (result is Result.Success && result.data.isNotEmpty()) {
            cache.save(result.data)
            _channels.value = result.data
        }
        return result
    }

    override suspend fun lastRefreshTimestamp(): Long? = cache.lastRefreshTimestamp()
}
