package com.hassan.livetv.ui.moviedetail

import com.hassan.livetv.data.model.MovieDetail

data class MovieDetailUiState(
    val detail: MovieDetail? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isResolvingTrailer: Boolean = false,
    val isResolvingPlay: Boolean = false,
    val streamResolveError: String? = null,
)
