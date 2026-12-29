package com.hassan.livetv.ui.settings

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.hassan.livetv.BuildConfig
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.local.ChannelCache
import com.hassan.livetv.data.local.PreferencesDataSource
import com.hassan.livetv.data.local.WatchTimeStore
import com.hassan.livetv.data.local.formatWatchTime
import com.hassan.livetv.data.remote.ChannelRemoteDataSource
import com.hassan.livetv.data.repository.ChannelRepositoryImpl
import com.hassan.livetv.data.repository.PreferencesRepositoryImpl
import com.hassan.livetv.ui.theme.AccentGold
import com.hassan.livetv.ui.theme.BackgroundDark
import com.hassan.livetv.ui.theme.CardBackgroundFocused
import com.hassan.livetv.ui.theme.OnBackground
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChannelWatchEntry(val id: String, val name: String, val totalMs: Long)

data class SettingsUiState(
    val autoPlay: Boolean = false,
    val autoReconnect: Boolean = true,
    val lastRefreshTimestamp: Long? = null,
    val channelCount: Int = 0,
    val isRefreshing: Boolean = false,
    val totalWatchTimeMs: Long = 0L,
    val watchTimeByChannel: List<ChannelWatchEntry> = emptyList(),
    val watchTimeExpanded: Boolean = false,
)

class SettingsViewModel(app: Application) : androidx.lifecycle.AndroidViewModel(app) {

    private val prefsRepo = PreferencesRepositoryImpl(PreferencesDataSource(app))
    private val channelRepo = ChannelRepositoryImpl(
        remoteDataSource = ChannelRemoteDataSource(),
        cache = ChannelCache(app),
    )
    private val watchTimeStore = WatchTimeStore(app)
    private val channelCache = ChannelCache(app)

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            channelRepo.loadCached()
        }
        viewModelScope.launch {
            combine(
                prefsRepo.autoPlayLastChannel,
                prefsRepo.autoReconnect,
                channelRepo.channels,
            ) { autoPlay, autoReconnect, channels ->
                Triple(autoPlay, autoReconnect, channels)
            }.collectLatest { (autoPlay, autoReconnect, channels) ->
                _state.update {
                    it.copy(
                        autoPlay = autoPlay,
                        autoReconnect = autoReconnect,
                        channelCount = channels.size,
                    )
                }
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(lastRefreshTimestamp = channelRepo.lastRefreshTimestamp()) }
        }
        viewModelScope.launch {
            val watchTime = watchTimeStore.loadAll()
            val nameMap = (channelCache.load() ?: emptyList()).associate { it.id to it.displayName }
            val byChannel = watchTime.entries
                .sortedByDescending { it.value }
                .map { (id, ms) -> ChannelWatchEntry(id, nameMap[id] ?: id, ms) }
            _state.update {
                it.copy(
                    totalWatchTimeMs = watchTime.values.sum(),
                    watchTimeByChannel = byChannel,
                )
            }
        }
    }

    fun setAutoPlay(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoPlay(enabled) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoReconnect(enabled) }
    }

    fun toggleWatchTimeExpanded() {
        _state.update { it.copy(watchTimeExpanded = !it.watchTimeExpanded) }
    }

    fun refreshChannels() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            channelRepo.refresh()
            _state.update {
                it.copy(
                    isRefreshing = false,
                    lastRefreshTimestamp = channelRepo.lastRefreshTimestamp(),
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val dateFormat = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Settings", color = OnBackground)

        SettingsSection("Playback") {
            SettingsToggleRow(
                label = "Auto-play last watched channel",
                checked = state.autoPlay,
                onCheckedChange = viewModel::setAutoPlay,
            )
            SettingsToggleRow(
                label = "Automatic reconnection",
                checked = state.autoReconnect,
                onCheckedChange = viewModel::setAutoReconnect,
            )
        }

        SettingsSection("Catalogue") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Last updated: ${
                            state.lastRefreshTimestamp?.let { dateFormat.format(Date(it)) } ?: "Never"
                        }",
                        color = OnBackground,
                    )
                    Text("${state.channelCount} channels", color = OnBackground)
                }
                Button(onClick = viewModel::refreshChannels) {
                    Text(if (state.isRefreshing) "Refreshing…" else "Refresh Channels")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.totalWatchTimeMs > 0L)
                               "Watch Time: ${formatWatchTime(state.totalWatchTimeMs)}"
                           else "Watch Time: 0m",
                    color = OnBackground,
                )
                if (state.watchTimeByChannel.isNotEmpty()) {
                    Button(onClick = viewModel::toggleWatchTimeExpanded) {
                        Text(if (state.watchTimeExpanded) "Hide" else "By Channel")
                    }
                }
            }

            AnimatedVisibility(visible = state.watchTimeExpanded) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = state.watchTimeByChannel, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = entry.name,
                                color = OnBackground,
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatWatchTime(entry.totalMs),
                                color = OnBackground.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }

        SettingsSection("About") {
            Text("Live TV v${BuildConfig.VERSION_NAME}", color = OnBackground)
            Text("Streams are only available on supported ISP networks.", color = OnBackground)
        }

        Button(onClick = onBack) {
            Text("Back")
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = OnBackground)
        content()
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) CardBackgroundFocused else androidx.compose.ui.graphics.Color.Transparent)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (isFocused) AccentGold else OnBackground)
        Switch(checked = checked, onCheckedChange = null)
    }
}
