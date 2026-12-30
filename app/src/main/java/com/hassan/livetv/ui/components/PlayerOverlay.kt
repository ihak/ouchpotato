package com.hassan.livetv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.hassan.livetv.R
import coil.compose.AsyncImage
import com.hassan.livetv.core.playback.PlaybackState
import com.hassan.livetv.core.playback.QosStats
import com.hassan.livetv.core.playback.SeekState
import com.hassan.livetv.core.playback.StreamQuality
import com.hassan.livetv.ui.player.PlayerUiState
import com.hassan.livetv.ui.theme.AccentGold
import com.hassan.livetv.ui.theme.LiveIndicator
import com.hassan.livetv.ui.theme.OnBackground
import com.hassan.livetv.ui.theme.SubtleText

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerOverlay(
    state: PlayerUiState,
    playPauseFocusRequester: FocusRequester,
    onPlayPause: () -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onChannelSwitch: (com.hassan.livetv.data.model.Channel) -> Unit,
    onShowQuickSwitch: () -> Unit,
    onHideQuickSwitch: () -> Unit,
    onToggleInfo: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekToLive: () -> Unit,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = state.overlayVisible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                            startY = 0.5f,
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.channel?.let { ch ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ch.logoUrl?.let { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        Text(
                            text = ch.displayName,
                            color = OnBackground,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.isLive) QualityBadge(state.qosStats.quality)
                    }
                }

                if (state.seekState.isSeekable) {
                    SeekBar(state.seekState)
                }

                // Row 1 — transport
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val isPlaying = state.playbackState is PlaybackState.Playing
                    val isBuffering = state.playbackState is PlaybackState.Buffering ||
                        state.playbackState is PlaybackState.Connecting ||
                        state.playbackState is PlaybackState.Reconnecting

                    Button(onClick = onPreviousChannel) { Text("◀ Prev") }
                    var playPauseFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .focusRequester(playPauseFocusRequester)
                            .onFocusChanged { playPauseFocused = it.isFocused },
                    ) {
                        if (isBuffering) {
                            Text("Buffering…")
                        } else if (isPlaying) {
                            Icon(
                                painterResource(R.drawable.ic_pause),
                                contentDescription = "Pause",
                                modifier = Modifier.size(16.dp),
                                tint = if (playPauseFocused) Color(0xFF171717) else Color.White,
                            )
                        } else {
                            Text("▶")
                        }
                    }
                    Button(onClick = onNextChannel) { Text("Next ▶") }
                }

                // Row 2 — seek controls (only when stream has a seekable window)
                if (state.seekState.isSeekable) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { onSeekBy(-10_000L) }) { Text("◀ 10s") }
                        Button(onClick = { onSeekBy(10_000L) }) { Text("10s ▶") }
                        if (state.isLive && !state.seekState.isAtLiveEdge) {
                            Button(onClick = onSeekToLive) { Text("▶ Live") }
                        }
                    }
                }

                // Row 3 — actions
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onFavoriteToggle) {
                        Text(if (state.isFavorite) "★ Favorited" else "☆ Favorite")
                    }
                    var channelsBtnFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = onShowQuickSwitch,
                        modifier = Modifier.onFocusChanged { channelsBtnFocused = it.isFocused },
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_tv),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (channelsBtnFocused) Color(0xFF171717) else Color.White,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Channels")
                    }
                    Button(onClick = onToggleInfo) {
                        Text(if (state.infoVisible) "Info ●" else "Info")
                    }
                }

                if (state.playbackState is PlaybackState.Error) {
                    Text(
                        text = (state.playbackState as PlaybackState.Error).message,
                        color = Color(0xFFFF6659),
                    )
                }

                AnimatedVisibility(visible = state.quickSwitchVisible) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                    ) {
                        items(items = state.channels, key = { it.id }) { ch ->
                            ChannelCard(
                                channel = ch,
                                isFavorite = false,
                                onSelected = {
                                    onChannelSwitch(ch)
                                    onHideQuickSwitch()
                                },
                                onFavoriteToggle = {},
                                modifier = Modifier.width(130.dp),
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.infoVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(24.dp),
        ) {
            InfoPanel(stats = state.qosStats)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SeekBar(state: SeekState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val trackColor = if (state.isAtLiveEdge) AccentGold else Color.White
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            // Track background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.Center)
                    .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
            )
            // Filled portion
            Box(
                modifier = Modifier
                    .fillMaxWidth(state.seekFraction)
                    .height(4.dp)
                    .align(Alignment.CenterStart)
                    .background(trackColor, RoundedCornerShape(2.dp))
            )
            // Knob at the tip of the filled portion
            Box(
                modifier = Modifier
                    .fillMaxWidth(state.seekFraction)
                    .align(Alignment.CenterStart),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(trackColor, CircleShape)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = state.offsetLabel,
                color = SubtleText,
                fontSize = 11.sp,
            )
            Text(
                text = "LIVE",
                color = if (state.isAtLiveEdge) AccentGold else SubtleText,
                fontSize = 11.sp,
                fontWeight = if (state.isAtLiveEdge) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QualityBadge(quality: StreamQuality) {
    val dotColor = when (quality) {
        StreamQuality.EXCELLENT -> Color(0xFF4CAF50)
        StreamQuality.GOOD -> Color(0xFFFFBD18)
        StreamQuality.POOR -> Color(0xFFCF6679)
        StreamQuality.UNKNOWN -> Color(0xFF9E9E9E)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(LiveIndicator, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(dotColor, CircleShape)
        )
        Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun InfoPanel(stats: QosStats) {
    Column(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        InfoRow("Resolution", stats.resolution)
        InfoRow("Video", stats.videoLabel)
        InfoRow("Audio", stats.audioLabel)
        InfoRow("Buffer", stats.bufferLabel)
        InfoRow("Network", stats.bandwidthLabel)
        InfoRow("Stalls", stats.stallCount.toString())
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun InfoRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = SubtleText, fontSize = 12.sp, modifier = Modifier.width(80.dp))
        Text(value, color = OnBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
