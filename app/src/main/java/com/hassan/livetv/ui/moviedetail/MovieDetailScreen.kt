package com.hassan.livetv.ui.moviedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.hassan.livetv.data.model.CastMember
import com.hassan.livetv.data.model.MovieDetail
import com.hassan.livetv.ui.components.ErrorView
import com.hassan.livetv.ui.components.LoadingIndicator
import com.hassan.livetv.ui.theme.AccentGold
import com.hassan.livetv.ui.theme.BackgroundDark
import com.hassan.livetv.ui.theme.CardBackground
import com.hassan.livetv.ui.theme.OnBackground
import com.hassan.livetv.ui.theme.SubtleText

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MovieDetailScreen(
    movieId: String,
    onBack: () -> Unit,
    onPlayVideo: (videoId: String) -> Unit,
    viewModel: MovieDetailViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(movieId) { viewModel.load(movieId) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark),
    ) {
        when {
            state.isLoading -> LoadingIndicator(modifier = Modifier.align(Alignment.Center))

            state.error != null && state.detail == null -> ErrorView(
                message = state.error!!,
                onRetry = { viewModel.load(movieId) },
                modifier = Modifier.align(Alignment.Center),
            )

            state.detail != null -> MovieDetailContent(
                detail = state.detail!!,
                isResolvingTrailer = state.isResolvingTrailer,
                isResolvingPlay = state.isResolvingPlay,
                streamResolveError = state.streamResolveError,
                onBack = onBack,
                onWatchTrailer = { viewModel.resolveTrailer { onPlayVideo(it) } },
                onPlayNow = { viewModel.resolvePlay { onPlayVideo(it) } },
                onDismissError = viewModel::clearStreamError,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MovieDetailContent(
    detail: MovieDetail,
    isResolvingTrailer: Boolean,
    isResolvingPlay: Boolean,
    streamResolveError: String?,
    onBack: () -> Unit,
    onWatchTrailer: () -> Unit,
    onPlayNow: () -> Unit,
    onDismissError: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen backdrop
        if (detail.bannerUrl != null) {
            AsyncImage(
                model = detail.bannerUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Dark gradient overlay — dark on left where text lives
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.85f),
                        0.6f to Color.Black.copy(alpha = 0.5f),
                        1f to Color.Transparent,
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(48.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: back button
            Button(onClick = onBack) { Text("← Back") }

            // Main content
            Column(
                modifier = Modifier.fillMaxWidth(0.55f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Title
                Text(
                    text = detail.title,
                    color = OnBackground,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Meta: year
                if (detail.year != null) {
                    Text(
                        text = detail.year,
                        color = AccentGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                // Description
                if (!detail.description.isNullOrBlank()) {
                    Text(
                        text = detail.description,
                        color = OnBackground.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Error from stream resolve
                if (streamResolveError != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(streamResolveError, color = Color(0xFFFF6659), fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = onDismissError) { Text("Dismiss") }
                    }
                }

                // Action buttons
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (detail.trailerVideoId != null) {
                        Button(onClick = onWatchTrailer) {
                            Text(if (isResolvingTrailer) "Loading…" else "▶ Watch Trailer")
                        }
                    }
                    if (detail.playVideoId != null) {
                        Button(onClick = onPlayNow) {
                            Text(if (isResolvingPlay) "Loading…" else "▶ Play Now")
                        }
                    }
                }
            }

            // Cast strip
            if (detail.cast.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cast", color = SubtleText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    LazyRow(
                        contentPadding = PaddingValues(end = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(detail.cast) { member ->
                            CastCard(member)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastCard(member: CastMember) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(CardBackground),
            contentAlignment = Alignment.Center,
        ) {
            if (member.photoUrl != null) {
                AsyncImage(
                    model = member.photoUrl,
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = member.name.take(1).uppercase(),
                    color = OnBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            text = member.name,
            color = OnBackground,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(72.dp),
        )
        Text(
            text = member.character,
            color = SubtleText,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(72.dp),
        )
    }
}
