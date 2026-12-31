package com.hassan.livetv.ui.moviedetail

import com.hassan.livetv.data.model.MovieDetail

data class MovieDetailUiState(
    val detail: MovieDetail? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)
