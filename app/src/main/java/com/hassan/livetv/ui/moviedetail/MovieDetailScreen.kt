package com.hassan.livetv.ui.moviedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.hassan.livetv.ui.theme.BackgroundDark
import com.hassan.livetv.ui.theme.OnBackground

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MovieDetailScreen(
    movieId: String,
    onBack: () -> Unit,
    onPlayVideo: (videoId: String) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(BackgroundDark),
        contentAlignment = Alignment.Center,
    ) {
        Text("Movie Detail — coming in Phase C (id=$movieId)", color = OnBackground)
    }
}
