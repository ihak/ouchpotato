package com.hassan.livetv.data.repository

import com.hassan.livetv.core.network.NetworkConfig
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.model.Movie
import com.hassan.livetv.data.model.MovieDetail
import com.hassan.livetv.data.model.MoviePage
import com.hassan.livetv.data.remote.MovieRemoteDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MovieRepository(
    private val remoteDataSource: MovieRemoteDataSource = MovieRemoteDataSource(),
) {

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    // videoId → exact embed URL as extracted from the detail page HTML
    private val embedUrlCache = mutableMapOf<String, String>()

    suspend fun sendHeartbeat(referer: String = NetworkConfig.MOVIE_LIST_URL) =
        remoteDataSource.sendHeartbeat(referer)

    suspend fun loadMovies(page: Int = 1): Result<MoviePage> {
        val result = remoteDataSource.fetchMovies(page)
        if (result is Result.Success) _movies.value = result.data.movies
        return result
    }

    suspend fun getMovieDetail(movieId: String): Result<MovieDetail> {
        val result = remoteDataSource.fetchMovieDetail(movieId)
        if (result is Result.Success) {
            val d = result.data
            d.trailerVideoId?.let { id -> d.trailerEmbedUrl?.let { url -> embedUrlCache[id] = url } }
            d.playVideoId?.let { id -> d.playEmbedUrl?.let { url -> embedUrlCache[id] = url } }
        }
        return result
    }

    suspend fun resolveStreamUrl(videoId: String, moviePageUrl: String? = null): Result<String> {
        val embedUrl = embedUrlCache[videoId]
            ?: "${NetworkConfig.VIDEO_EMBED_BASE_URL}/$videoId"  // fallback
        return remoteDataSource.fetchStreamUrl(embedUrl, moviePageUrl)
    }
}
