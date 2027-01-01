package com.hassan.livetv.ui.movieplayer

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.hassan.livetv.R
import com.hassan.livetv.core.playback.PlaybackState
import com.hassan.livetv.core.playback.SeekState
import com.hassan.livetv.ui.player.PlayerUiState
import com.hassan.livetv.ui.theme.AccentGold

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MoviePlayerOverlay(
    state: PlayerUiState,
    isEnded: Boolean,
    playPauseFocusRequester: FocusRequester,
    onPlayPause: () -> Unit,
    onReplay: () -> Unit,
    onBack: () -> Unit,
    onSeekBy: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val replayFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isEnded) {
        if (isEnded) runCatching { replayFocusRequester.requestFocus() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Normal transport overlay
        AnimatedVisibility(
            visible = state.overlayVisible && !isEnded,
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
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.seekState.windowDurationMs > 0L) {
                    MovieSeekBar(
                        seekState = state.seekState,
                        onSeekBy = onSeekBy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Transport: ◀10s  play/pause  10s▶
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val isPlaying = state.playbackState is PlaybackState.Playing
                    val isBuffering = state.playbackState is PlaybackState.Buffering ||
                        state.playbackState is PlaybackState.Connecting ||
                        state.playbackState is PlaybackState.Reconnecting

                    Button(onClick = { onSeekBy(-10_000L) }) { Text("◀ 10s") }

                    var playPauseFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .focusRequester(playPauseFocusRequester)
                            .onFocusChanged { playPauseFocused = it.isFocused },
                    ) {
                        when {
                            isBuffering -> Text("Buffering…")
                            isPlaying -> Icon(
                                painterResource(R.drawable.ic_pause),
                                contentDescription = "Pause",
                                modifier = Modifier.size(16.dp),
                                tint = if (playPauseFocused) Color(0xFF171717) else Color.White,
                            )
                            else -> Text("▶")
                        }
                    }

                    Button(onClick = { onSeekBy(10_000L) }) { Text("10s ▶") }
                }

                if (state.playbackState is PlaybackState.Error) {
                    Text(
                        text = (state.playbackState as PlaybackState.Error).message,
                        color = Color(0xFFFF6659),
                    )
                }
            }
        }

        // Ended overlay — permanent until user acts
        AnimatedVisibility(
            visible = isEnded,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Text(
                        text = "Finished",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Button(
                            onClick = onReplay,
                            modifier = Modifier.focusRequester(replayFocusRequester),
                        ) { Text("↺ Replay") }
                        Button(onClick = onBack) { Text("← Back") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MovieSeekBar(
    seekState: SeekState,
    onSeekBy: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val trackColor = if (focused) AccentGold else Color.White
    val trackHeight = if (focused) 6.dp else 4.dp

    Column(
        modifier = modifier
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> { onSeekBy(-30_000L); true }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> { onSeekBy(30_000L); true }
                        else -> false
                    }
                } else false
            },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            // Track background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .align(Alignment.Center)
                    .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
            )
            // Filled portion
            Box(
                modifier = Modifier
                    .fillMaxWidth(seekState.seekFraction)
                    .height(trackHeight)
                    .align(Alignment.CenterStart)
                    .background(trackColor, RoundedCornerShape(3.dp))
            )
            // Knob
            Box(
                modifier = Modifier
                    .fillMaxWidth(seekState.seekFraction)
                    .align(Alignment.CenterStart),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (focused) 14.dp else 12.dp)
                        .background(trackColor, CircleShape)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMs(seekState.currentPositionMs),
                color = if (focused) AccentGold else Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = if (focused) FontWeight.Medium else FontWeight.Normal,
            )
            Text(
                text = formatMs(seekState.windowDurationMs),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
            )
        }

        if (focused) {
            Text(
                text = "◀ / ▶  seek 30s",
                color = AccentGold.copy(alpha = 0.8f),
                fontSize = 10.sp,
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSecs = ms / 1000
    val h = totalSecs / 3600
    val m = (totalSecs % 3600) / 60
    val s = totalSecs % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
