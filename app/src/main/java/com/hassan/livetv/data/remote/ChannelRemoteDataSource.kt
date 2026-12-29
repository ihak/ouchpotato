package com.hassan.livetv.data.remote

import com.hassan.livetv.core.network.HttpClient
import com.hassan.livetv.core.network.NetworkConfig
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.model.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

class ChannelRemoteDataSource(
    private val parser: ChannelHtmlParser = ChannelHtmlParser(),
) {

    suspend fun fetchChannels(): Result<List<Channel>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(NetworkConfig.CATALOGUE_URL)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.5")
                .header("Connection", "keep-alive")
                .build()

            android.util.Log.d("LiveTV", "Making HTTP request to ${NetworkConfig.CATALOGUE_URL}")
            val html = HttpClient.instance.newCall(request).execute().use { response ->
                android.util.Log.d("LiveTV", "HTTP response: ${response.code}")
                if (!response.isSuccessful) {
                    return@withContext Result.Error("HTTP ${response.code}: ${response.message}")
                }
                response.body?.string()
                    ?: return@withContext Result.Error("Empty response body")
            }

            android.util.Log.d("LiveTV", "HTML length=${html.length}")
            val channels = parser.parse(html, NetworkConfig.CATALOGUE_URL)
            android.util.Log.d("LiveTV", "Parsed ${channels.size} channels")
            if (channels.isEmpty()) {
                android.util.Log.d("LiveTV", "HTML snippet: ${html.take(500)}")
                return@withContext Result.Error("No channels found in catalogue. The website structure may have changed.")
            }

            Result.Success(channels)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown network error", e)
        }
    }
}
