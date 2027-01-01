package com.hassan.livetv.data.remote

import com.hassan.livetv.data.model.Movie
import com.hassan.livetv.data.model.MoviePage
import org.jsoup.Jsoup

class MovieListParser {

    fun parse(html: String, baseUrl: String): MoviePage {
        if (html.isBlank()) return MoviePage(emptyList(), hasNextPage = false, hasPrevPage = false)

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

        // <a class="paging-no-anc paging-prev ..."> means disabled (page 1)
        val hasPrevPage = doc.selectFirst("a.paging-prev")
            ?.hasClass("paging-no-anc") == false

        // <a class="paging-next ..."> has a real href when there is a next page
        val nextHref = doc.selectFirst("a.paging-next")?.attr("href") ?: ""
        val hasNextPage = nextHref.isNotBlank() && !nextHref.contains("void(0)")

        return MoviePage(movies, hasNextPage = hasNextPage, hasPrevPage = hasPrevPage)
    }

    private fun extractBackgroundUrl(style: String): String? {
        val match = Regex("""url\(['"]?([^'")\s]+)['"]?\)""").find(style)
        return match?.groupValues?.getOrNull(1)?.ifBlank { null }
    }
}
