package com.hassan.livetv.data.remote

import com.hassan.livetv.data.model.Movie
import org.jsoup.Jsoup

class MovieListParser {

    fun parse(html: String, baseUrl: String): List<Movie> {
        if (html.isBlank()) return emptyList()

        val doc = Jsoup.parse(html, baseUrl)
        val seen = mutableSetOf<String>()
        val movies = mutableListOf<Movie>()

        doc.select("a.dd-card-link").forEach { anchor ->
            runCatching {
                val href = anchor.attr("abs:href").trim().ifBlank { return@forEach }
                val id = href.trimEnd('/').substringAfterLast('/').ifBlank { return@forEach }
                if (id in seen) return@forEach
                seen.add(id)

                val title = anchor.selectFirst("h5.card-title")?.text()?.trim()
                    ?.ifBlank { null } ?: return@forEach

                val releaseDate = anchor.selectFirst("small.card-text")?.text()?.trim()
                    ?.ifBlank { null }

                val thumbnailUrl = anchor.selectFirst("div[style]")
                    ?.attr("style")
                    ?.let { extractBackgroundUrl(it) }

                movies.add(
                    Movie(
                        id = id,
                        title = title,
                        thumbnailUrl = thumbnailUrl,
                        releaseDate = releaseDate,
                        pageUrl = href,
                    )
                )
            }
        }

        return movies
    }

    private fun extractBackgroundUrl(style: String): String? {
        val match = Regex("""url\(['"]?([^'")\s]+)['"]?\)""").find(style)
        return match?.groupValues?.getOrNull(1)?.ifBlank { null }
    }
}
