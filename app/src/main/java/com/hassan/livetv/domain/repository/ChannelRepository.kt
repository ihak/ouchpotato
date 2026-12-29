package com.hassan.livetv.domain.repository

import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.model.Channel
import kotlinx.coroutines.flow.Flow

interface ChannelRepository {
    val channels: Flow<List<Channel>>
    suspend fun refresh(): Result<List<Channel>>
    suspend fun lastRefreshTimestamp(): Long?
}
