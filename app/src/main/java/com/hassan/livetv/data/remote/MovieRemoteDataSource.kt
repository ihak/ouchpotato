package com.hassan.livetv.data.remote

import com.hassan.livetv.core.network.HttpClient
import com.hassan.livetv.core.network.NetworkConfig
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.model.Movie
import com.hassan.livetv.data.model.MovieDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

class MovieRemoteDataSource(
    private val listParser: MovieListParser = MovieListParser(),
    private val detailParser: MovieDetailParser = MovieDetailParser(),
    private val embedParser: VideoEmbedParser = VideoEmbedParser(),
) {

    suspend fun fetchMovies(): Result<List<Movie>> = withContext(Dispatchers.IO) {
        fetch(NetworkConfig.MOVIE_LIST_URL) { html ->
            val movies = listParser.parse(html, NetworkConfig.MOVIE_LIST_URL)
            if (movies.isEmpty()) Result.Error("No movies found. The website structure may have changed.")
            else Result.Success(movies)
        }
    }

    suspend fun fetchMovieDetail(movieId: String): Result<MovieDetail> = withContext(Dispatchers.IO) {
        val url = "${NetworkConfig.MOVIE_BASE_URL}/$movieId"
        fetch(url) { html ->
            val detail = detailParser.parse(html, movieId, url)
            if (detail == null) Result.Error("Could not parse movie detail for $movieId")
            else Result.Success(detail)
        }
    }

    suspend fun fetchStreamUrl(videoId: String): Result<String> = withContext(Dispatchers.IO) {
        val url = "${NetworkConfig.VIDEO_EMBED_BASE_URL}/$videoId"
        fetch(url) { html ->
            val streamUrl = embedParser.parse(html)
            if (streamUrl.isNullOrBlank()) Result.Error("No stream URL found for video $videoId")
            else Result.Success(streamUrl)
        }
    }

    private fun <T> fetch(url: String, transform: (String) -> Result<T>): Result<T> {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.5")
                .build()

            val html = HttpClient.instance.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return Result.Error("HTTP ${response.code}: ${response.message}")
                }
                response.body?.string() ?: return Result.Error("Empty response body")
            }

            transform(html)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown network error", e)
        }
    }
}
