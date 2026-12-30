package com.hassan.livetv.data.repository

import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.model.Movie
import com.hassan.livetv.data.model.MovieDetail
import com.hassan.livetv.data.remote.MovieRemoteDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MovieRepository(
    private val remoteDataSource: MovieRemoteDataSource = MovieRemoteDataSource(),
) {

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    suspend fun loadMovies(): Result<List<Movie>> {
        val result = remoteDataSource.fetchMovies()
        if (result is Result.Success) {
            _movies.value = result.data
        }
        return result
    }

    suspend fun getMovieDetail(movieId: String): Result<MovieDetail> =
        remoteDataSource.fetchMovieDetail(movieId)

    suspend fun resolveStreamUrl(videoId: String): Result<String> =
        remoteDataSource.fetchStreamUrl(videoId)
}
