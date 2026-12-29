package com.hassan.livetv.data.remote

import com.hassan.livetv.data.model.Channel
import com.hassan.livetv.data.model.ChannelCategory
import com.hassan.livetv.data.remote.CategoryMapper
import org.jsoup.Jsoup
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class ChannelHtmlParser {

    fun parse(html: String, baseUrl: String): List<Channel> {
        if (html.isBlank()) return emptyList()

        val doc = Jsoup.parse(html, baseUrl)
        val anchors = doc.select("a.list-anc")
        val seen = mutableSetOf<String>()
        val channels = mutableListOf<Channel>()

        anchors.forEachIndexed { index, anchor ->
            runCatching {
                val dataLink = anchor.attr("data-link").trim()
                val dataUrl = anchor.attr("data-url").trim()
                val title = anchor.attr("title").trim().ifBlank {
                    anchor.selectFirst("img")?.attr("alt")?.trim() ?: ""
                }
                val imgSrc = anchor.selectFirst("img")?.attr("src")?.trim()

                val streamUrl = extractStreamUrl(dataLink) ?: return@forEachIndexed
                val id = extractChannelId(dataUrl).ifBlank { return@forEachIndexed }
                val name = title.ifBlank { return@forEachIndexed }

                if (id in seen) return@forEachIndexed
                seen.add(id)

                val displayName = cleanDisplayName(name)
                val logoUrl = resolveUrl(imgSrc, baseUrl)
                val category = CategoryMapper.categorize(name, id)

                channels.add(
                    Channel(
                        id = id,
                        name = name,
                        displayName = displayName,
                        logoUrl = logoUrl,
                        pageUrl = dataUrl,
                        streamUrl = streamUrl,
                        category = category,
                        sortOrder = index,
                    )
                )
            }
        }

        return channels
    }

    private fun extractStreamUrl(dataLink: String): String? {
        if (dataLink.isBlank()) return null
        return try {
            val uri = URI(dataLink)
            val query = uri.query ?: return null
            val params = parseQueryParams(query)
            params["serverpath"]?.let { url ->
                if (url.isNotBlank()) url else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        return query.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx < 0) return@mapNotNull null
            val key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8.name())
            val value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name())
            key to value
        }.toMap()
    }

    private fun extractChannelId(dataUrl: String): String {
        if (dataUrl.isBlank()) return ""
        return dataUrl.trimEnd('/').substringAfterLast('/')
    }

    private fun resolveUrl(url: String?, baseUrl: String): String? {
        if (url.isNullOrBlank()) return null
        return try {
            if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                URI(baseUrl).resolve(url).toString()
            }
        } catch (_: Exception) {
            url
        }
    }

    private fun cleanDisplayName(raw: String): String {
        // Strip leading sort prefixes like "08 ", "03 ", ".00 ", "09. "
        // but preserve channel names that are numbers themselves (e.g. "92 News", "24 News")
        val stripped = raw
            .replace(Regex("^\\d{1,2}\\.\\s+"), "")  // "09. Ary Music" → "Ary Music"
            .replace(Regex("^\\.\\d{2}\\s+"), "")     // ".00 Saudi Quran" → "Saudi Quran"
            .replace(Regex("^\\d{2}\\s+(?=\\D)"), "") // "08 Ten Sports" → "Ten Sports"
            .trim()
        return stripped.ifBlank { raw.trim() }
    }
}
