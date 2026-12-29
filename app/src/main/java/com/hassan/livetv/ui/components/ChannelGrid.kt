package com.hassan.livetv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hassan.livetv.data.model.Channel

@Composable
fun ChannelGrid(
    channels: List<Channel>,
    favoriteIds: Set<String>,
    onChannelSelected: (Channel) -> Unit,
    onFavoriteToggled: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        items(items = channels, key = { it.id }) { channel ->
            ChannelCard(
                channel = channel,
                isFavorite = channel.id in favoriteIds,
                onSelected = { onChannelSelected(channel) },
                onFavoriteToggle = { onFavoriteToggled(channel.id) },
            )
        }
    }
}
