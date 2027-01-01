package com.hassan.livetv.ui.movies

import com.hassan.livetv.data.model.Movie

data class MoviesUiState(
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentPage: Int = 1,
    val hasNextPage: Boolean = false,
    val hasPrevPage: Boolean = false,
)
