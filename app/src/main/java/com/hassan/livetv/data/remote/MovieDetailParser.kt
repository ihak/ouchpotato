package com.hassan.livetv.data.remote

import com.hassan.livetv.data.model.CastMember
import com.hassan.livetv.data.model.MovieDetail
import org.jsoup.Jsoup

class MovieDetailParser {

    fun parse(html: String, movieId: String, baseUrl: String): MovieDetail? {
        if (html.isBlank()) return null

        val doc = Jsoup.parse(html, baseUrl)

        val title = doc.selectFirst("h1.big-title")?.text()?.trim()
            ?: doc.title().substringBefore(" -").trim()

        // Description from meta tag is reliably the full text without truncation on-page
        val description = doc.selectFirst("meta[name=DESCRIPTION]")?.attr("content")?.trim()
            ?.ifBlank { null }
            ?: doc.selectFirst("p.check-overflow")?.text()?.trim()?.ifBlank { null }

        // Year from the calendar span: <span class="me-3"><i class="fa-calendar-alt"></i> 2026</span>
        val year = doc.select("span.me-3").firstOrNull { el ->
            el.selectFirst("i.fa-calendar-alt") != null
        }?.ownText()?.trim()?.let { text ->
            Regex("""\b(19|20)\d{2}\b""").find(text)?.value
        }

        // Banner: div.hero-image[style*="background-image"]
        val bannerUrl = doc.selectFirst("div.hero-image[style]")
            ?.attr("style")
            ?.let { extractBackgroundUrl(it) }

        // Thumbnail from meta og:image or the first movie image
        val thumbnailUrl = doc.selectFirst("meta[property=og:image]")?.attr("content")?.trim()
            ?.ifBlank { null }

        // Embed URLs from buttons — keep the exact URL from data-src (preserves case and double-slash)
        var trailerEmbedUrl: String? = null
        var playEmbedUrl: String? = null
        doc.select("a[data-src*=embed]").forEach { btn ->
            val dataSrc = btn.attr("data-src").substringBefore('?').trim()
            if (dataSrc.isBlank()) return@forEach
            val text = btn.text().lowercase()
            when {
                "trailer" in text || btn.hasClass("trailer") -> trailerEmbedUrl = dataSrc
                "play" in text && playEmbedUrl == null -> playEmbedUrl = dataSrc
            }
        }

        // Cast from ul.list-cast li
        val cast = doc.select("ul.list-cast li").mapNotNull { li ->
            val name = li.selectFirst("div.artist-name a")?.text()?.trim()
                ?.ifBlank { null } ?: return@mapNotNull null
            val character = li.selectFirst("div.artist-character-name div")?.text()?.trim()
                ?: ""
            val photoUrl = li.selectFirst("img.img-circle")?.attr("abs:src")?.trim()
                ?.ifBlank { null }
            CastMember(name = name, character = character, photoUrl = photoUrl)
        }

        return MovieDetail(
            id = movieId,
            title = title,
            description = description,
            year = year,
            bannerUrl = bannerUrl,
            thumbnailUrl = thumbnailUrl,
            trailerEmbedUrl = trailerEmbedUrl,
            playEmbedUrl = playEmbedUrl,
            cast = cast,
            pageUrl = baseUrl,
        )
    }

    private fun extractBackgroundUrl(style: String): String? {
        val match = Regex("""url\(['"]?([^'")\s]+)['"]?\)""").find(style)
        return match?.groupValues?.getOrNull(1)?.ifBlank { null }
    }
}
