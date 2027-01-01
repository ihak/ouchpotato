package com.hassan.livetv.data.remote

import com.hassan.livetv.core.network.MovieHttpClient
import com.hassan.livetv.core.network.NetworkConfig
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.model.Movie
import com.hassan.livetv.data.model.MovieDetail
import com.hassan.livetv.data.model.MoviePage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

class MovieRemoteDataSource(
    private val listParser: MovieListParser = MovieListParser(),
    private val detailParser: MovieDetailParser = MovieDetailParser(),
    private val embedParser: VideoEmbedParser = VideoEmbedParser(),
) {

    suspend fun sendHeartbeat(referer: String = NetworkConfig.MOVIE_LIST_URL) = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("http://www.dodear.com//en/heartBeat")
                .post(ByteArray(0).toRequestBody(null))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "*/*")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Origin", "http://www.dodear.com")
                .header("Referer", referer)
                .build()
            MovieHttpClient.instance.newCall(request).execute().close()
        }
    }

    suspend fun fetchMovies(page: Int = 1): Result<MoviePage> = withContext(Dispatchers.IO) {
        val url = if (page == 1) NetworkConfig.MOVIE_LIST_URL
                  else "${NetworkConfig.MOVIE_LIST_URL}?p=$page"
        fetch(url, referer = NetworkConfig.SITE_BASE_URL) { html ->
            val moviePage = listParser.parse(html, url)
            if (moviePage.movies.isEmpty()) Result.Error("No movies found. The website structure may have changed.")
            else Result.Success(moviePage)
        }
    }

    suspend fun fetchMovieDetail(movieId: String): Result<MovieDetail> = withContext(Dispatchers.IO) {
        val url = "${NetworkConfig.MOVIE_BASE_URL}/$movieId"
        fetch(url, referer = NetworkConfig.MOVIE_BASE_URL) { html ->
            val detail = detailParser.parse(html, movieId, url)
            if (detail == null) Result.Error("Could not parse movie detail for $movieId")
            else Result.Success(detail)
        }
    }

    suspend fun fetchStreamUrl(embedUrl: String, moviePageUrl: String? = null): Result<String> = withContext(Dispatchers.IO) {
        fetch(embedUrl, referer = moviePageUrl ?: NetworkConfig.MOVIE_BASE_URL) { html ->
            val streamUrl = embedParser.parse(html)
            if (streamUrl.isNullOrBlank()) Result.Error("No stream URL found at $embedUrl")
            else Result.Success(streamUrl)
        }
    }

    private fun <T> fetch(url: String, referer: String, transform: (String) -> Result<T>): Result<T> {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Referer", referer)
                .build()

            val html = MovieHttpClient.instance.newCall(request).execute().use { response ->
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
