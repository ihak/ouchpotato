package com.hassan.livetv.ui.player

import android.app.Activity
import android.view.KeyEvent
import com.hassan.livetv.core.playback.PlaybackState
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.ui.PlayerView
import com.hassan.livetv.ui.components.PlayerOverlay

@Composable
fun PlayerScreen(
    channelId: String,
    onBack: () -> Unit,
    viewModel: PlayerViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val activity = LocalContext.current as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.playbackController.pause()
                Lifecycle.Event.ON_RESUME -> viewModel.playbackController.resume()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(channelId) {
        viewModel.loadAndPlay(channelId)
        focusRequester.requestFocus()
    }

    // When overlay appears, move focus to play/pause button so D-pad can navigate
    // When overlay hides, return focus to root so key events are captured again
    LaunchedEffect(state.overlayVisible) {
        if (state.overlayVisible) {
            runCatching { playPauseFocusRequester.requestFocus() }
        } else {
            runCatching { focusRequester.requestFocus() }
        }
    }

    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            viewModel.playbackController.pause()
        }
    }

    BackHandler {
        when {
            state.infoVisible -> viewModel.toggleInfo()
            state.quickSwitchVisible -> viewModel.hideQuickSwitch()
            state.overlayVisible -> viewModel.hideOverlay()
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            viewModel.showOverlay()
                            false
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!state.overlayVisible && state.seekState.isSeekable) {
                                viewModel.seekBy(-10_000L)
                            } else {
                                viewModel.showOverlay()
                            }
                            false
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!state.overlayVisible && state.seekState.isSeekable) {
                                viewModel.seekBy(10_000L)
                            } else {
                                viewModel.showOverlay()
                            }
                            false
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            if (!state.overlayVisible) {
                                val isPlaying = state.playbackState is PlaybackState.Playing
                                if (isPlaying) {
                                    // Playing: show overlay first, let the user press again to pause
                                    viewModel.showOverlay()
                                } else {
                                    // Paused: play immediately and show overlay
                                    viewModel.togglePlayPause()
                                    viewModel.showOverlay()
                                }
                                true
                            } else {
                                // Overlay visible: propagate to the focused button
                                false
                            }
                        }
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        KeyEvent.KEYCODE_MEDIA_PLAY,
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            viewModel.togglePlayPause()
                            true
                        }
                        KeyEvent.KEYCODE_CHANNEL_UP,
                        KeyEvent.KEYCODE_PAGE_UP -> {
                            viewModel.nextChannel()
                            true
                        }
                        KeyEvent.KEYCODE_CHANNEL_DOWN,
                        KeyEvent.KEYCODE_PAGE_DOWN -> {
                            viewModel.previousChannel()
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = viewModel.playbackController.player
                    // Don't let PlayerView steal key events
                    isFocusable = false
                    isFocusableInTouchMode = false
                }
            },
            update = { view ->
                view.player = viewModel.playbackController.player
            },
            modifier = Modifier.fillMaxSize(),
        )

        PlayerOverlay(
            state = state,
            playPauseFocusRequester = playPauseFocusRequester,
            onPlayPause = viewModel::togglePlayPause,
            onPreviousChannel = viewModel::previousChannel,
            onNextChannel = viewModel::nextChannel,
            onFavoriteToggle = viewModel::toggleFavorite,
            onChannelSwitch = viewModel::switchToChannel,
            onShowQuickSwitch = viewModel::showQuickSwitch,
            onHideQuickSwitch = viewModel::hideQuickSwitch,
            onToggleInfo = viewModel::toggleInfo,
            onSeekBy = viewModel::seekBy,
            onSeekToLive = viewModel::seekToLive,
            onUserInteraction = viewModel::showOverlay,
        )
    }
}
