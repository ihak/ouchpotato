package com.hassan.livetv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hassan.livetv.data.local.formatWatchTime
import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.ui.components.CategoryNavigation
import com.hassan.livetv.ui.components.ChannelGrid
import com.hassan.livetv.ui.components.ErrorView
import com.hassan.livetv.ui.components.LoadingIndicator
import com.hassan.livetv.ui.components.TopBar
import com.hassan.livetv.ui.theme.BackgroundDark

@Composable
fun HomeScreen(
    onChannelSelected: (Channel) -> Unit,
    onSettingsClicked: () -> Unit,
    onMoviesClicked: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(state.autoPlayChannelId) {
        val channelId = state.autoPlayChannelId ?: return@LaunchedEffect
        viewModel.consumeAutoPlay()
        onChannelSelected(state.channels.first { it.id == channelId })
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshWatchTime()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                onSearchQueryChange = viewModel::search,
                onRefresh = viewModel::refresh,
                onSettingsClicked = onSettingsClicked,
                onMoviesClicked = onMoviesClicked,
                isRefreshing = state.isRefreshing,
                watchTime = if (state.totalWatchTimeMs > 0L) formatWatchTime(state.totalWatchTimeMs) else null,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                CategoryNavigation(
                    selectedCategory = state.selectedCategory,
                    favoriteCount = state.channels.count { it.id in state.favoriteIds },
                    onCategorySelected = viewModel::selectCategory,
                    modifier = Modifier
                        .width(200.dp)
                        .fillMaxHeight(),
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        state.isLoading -> LoadingIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )

                        state.channels.isEmpty() && (state.error != null || state.refreshError != null) -> ErrorView(
                            message = state.error ?: state.refreshError ?: "Failed to load channels.",
                            onRetry = viewModel::refresh,
                            modifier = Modifier.align(Alignment.Center),
                        )

                        else -> ChannelGrid(
                            channels = state.filteredChannels,
                            favoriteIds = state.favoriteIds,
                            onChannelSelected = onChannelSelected,
                            onFavoriteToggled = viewModel::toggleFavorite,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
