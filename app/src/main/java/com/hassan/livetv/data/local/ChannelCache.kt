package com.hassan.livetv.data.local

import android.content.Context
import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.data.model.ChannelCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ChannelCache(context: Context) {

    private val cacheFile = File(context.filesDir, "channel_catalogue.json")
    private val timestampFile = File(context.filesDir, "catalogue_timestamp.txt")

    suspend fun save(channels: List<Channel>) = withContext(Dispatchers.IO) {
        val array = JSONArray()
        channels.forEach { ch ->
            array.put(JSONObject().apply {
                put("id", ch.id)
                put("name", ch.name)
                put("displayName", ch.displayName)
                put("logoUrl", ch.logoUrl ?: "")
                put("pageUrl", ch.pageUrl)
                put("streamUrl", ch.streamUrl)
                put("category", ch.category.name)
                put("sortOrder", ch.sortOrder)
            })
        }
        val tmp = File(cacheFile.parent, "channel_catalogue.tmp")
        tmp.writeText(array.toString())
        tmp.renameTo(cacheFile)
        timestampFile.writeText(System.currentTimeMillis().toString())
    }

    suspend fun load(): List<Channel>? = withContext(Dispatchers.IO) {
        if (!cacheFile.exists()) return@withContext null
        try {
            val text = cacheFile.readText()
            val array = JSONArray(text)
            val channels = mutableListOf<Channel>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val logoUrl = obj.getString("logoUrl").ifBlank { null }
                val category = runCatching {
                    ChannelCategory.valueOf(obj.getString("category"))
                }.getOrDefault(ChannelCategory.OTHER)
                channels.add(
                    Channel(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        displayName = obj.getString("displayName"),
                        logoUrl = logoUrl,
                        pageUrl = obj.getString("pageUrl"),
                        streamUrl = obj.getString("streamUrl"),
                        category = category,
                        sortOrder = obj.getInt("sortOrder"),
                    )
                )
            }
            channels
        } catch (_: Exception) {
            null
        }
    }

    suspend fun lastRefreshTimestamp(): Long? = withContext(Dispatchers.IO) {
        if (!timestampFile.exists()) null
        else timestampFile.readText().toLongOrNull()
    }

    fun exists(): Boolean = cacheFile.exists()
}
