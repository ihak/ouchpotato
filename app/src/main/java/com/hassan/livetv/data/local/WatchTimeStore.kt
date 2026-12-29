package com.hassan.livetv.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class WatchTimeStore(context: Context) {

    private val file = File(context.filesDir, "watch_time.json")

    suspend fun addTime(channelId: String, durationMs: Long) = withContext(Dispatchers.IO) {
        if (durationMs < 1_000) return@withContext
        val current = loadAll().toMutableMap()
        current[channelId] = (current[channelId] ?: 0L) + durationMs
        val json = JSONObject().apply { current.forEach { (k, v) -> put(k, v) } }
        val tmp = File(file.parent, "watch_time.tmp")
        tmp.writeText(json.toString())
        tmp.renameTo(file)
    }

    suspend fun loadAll(): Map<String, Long> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyMap()
        try {
            val json = JSONObject(file.readText())
            buildMap { json.keys().forEach { key -> put(key, json.getLong(key)) } }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun totalMs(): Long = loadAll().values.sum()
}

fun formatWatchTime(ms: Long): String {
    val totalMinutes = ms / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        totalMinutes < 1L -> "< 1m"
        hours == 0L -> "${minutes}m"
        minutes == 0L -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}
