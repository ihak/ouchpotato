package com.hassan.livetv.ui.navigation

import android.app.Activity
import android.view.KeyEvent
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
import androidx.compose.ui.Alignment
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
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.hassan.livetv.ui.components.PlayerOverlay
import com.hassan.livetv.ui.movieplayer.MoviePlayerViewModel

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MoviePlayerScreen(
    videoId: String,
    onBack: () -> Unit,
    viewModel: MoviePlayerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val playerState = uiState.playerState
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

    LaunchedEffect(videoId) {
        viewModel.loadAndPlay(videoId)
        focusRequester.requestFocus()
    }

    LaunchedEffect(playerState.overlayVisible) {
        if (playerState.overlayVisible) runCatching { playPauseFocusRequester.requestFocus() }
        else runCatching { focusRequester.requestFocus() }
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
            playerState.infoVisible -> viewModel.toggleInfo()
            playerState.overlayVisible -> viewModel.hideOverlay()
            else -> onBack()
        }
    }

    // Error state before stream resolves
    if (uiState.streamUrl == null && uiState.streamError != null) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Text(uiState.streamError!!, color = Color.White)
        }
        return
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
                        KeyEvent.KEYCODE_DPAD_DOWN,
                        KeyEvent.KEYCODE_DPAD_LEFT,
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            viewModel.showOverlay(); false
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            if (!playerState.overlayVisible) { viewModel.showOverlay(); true }
                            else false
                        }
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        KeyEvent.KEYCODE_MEDIA_PLAY,
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            viewModel.togglePlayPause(); true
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
                    isFocusable = false
                    isFocusableInTouchMode = false
                }
            },
            update = { view -> view.player = viewModel.playbackController.player },
            modifier = Modifier.fillMaxSize(),
        )

        PlayerOverlay(
            state = playerState,
            playPauseFocusRequester = playPauseFocusRequester,
            onPlayPause = viewModel::togglePlayPause,
            onPreviousChannel = {},
            onNextChannel = {},
            onFavoriteToggle = {},
            onChannelSwitch = {},
            onShowQuickSwitch = {},
            onHideQuickSwitch = {},
            onToggleInfo = viewModel::toggleInfo,
            onSeekBy = viewModel::seekBy,
            onSeekToLive = {},
            onUserInteraction = viewModel::showOverlay,
        )
    }
}
