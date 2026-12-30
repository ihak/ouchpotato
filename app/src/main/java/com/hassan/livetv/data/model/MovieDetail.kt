package com.hassan.livetv.data.model

data class MovieDetail(
    val id: String,
    val title: String,
    val description: String?,
    val year: String?,
    val bannerUrl: String?,
    val thumbnailUrl: String?,
    val trailerVideoId: String?,
    val playVideoId: String?,
    val cast: List<CastMember>,
)
