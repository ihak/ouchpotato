package com.hassan.livetv.data.model

data class MovieDetail(
    val id: String,
    val title: String,
    val description: String?,
    val year: String?,
    val bannerUrl: String?,
    val thumbnailUrl: String?,
    // Full embed URLs exactly as found in data-src (e.g. http://www.dodear.com//en/Videos/embed/429062)
    val trailerEmbedUrl: String?,
    val playEmbedUrl: String?,
    val cast: List<CastMember>,
    val pageUrl: String = "",
) {
    val trailerVideoId: String? get() = trailerEmbedUrl?.substringBefore('?')?.trimEnd('/')?.substringAfterLast('/')
    val playVideoId: String? get() = playEmbedUrl?.substringBefore('?')?.trimEnd('/')?.substringAfterLast('/')
}
