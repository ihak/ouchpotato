package com.hassan.livetv.ui.movies

import com.hassan.livetv.data.model.Movie

data class MoviesUiState(
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)
