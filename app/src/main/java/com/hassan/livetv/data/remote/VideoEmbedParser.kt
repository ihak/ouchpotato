package com.hassan.livetv.data.remote

import org.jsoup.Jsoup

class VideoEmbedParser {

    fun parse(html: String): String? {
        if (html.isBlank()) return null
        val doc = Jsoup.parse(html)
        // <source src="http://videos.files.dodear.com/.../{hash}-720p.mp4" .../>
        return doc.selectFirst("source[src]")?.attr("src")?.trim()?.ifBlank { null }
    }
}
