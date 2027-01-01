package com.hassan.livetv.data.model

data class MoviePage(
    val movies: List<Movie>,
    val hasNextPage: Boolean,
    val hasPrevPage: Boolean,
)
