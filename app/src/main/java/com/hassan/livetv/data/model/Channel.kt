package com.hassan.livetv.data.model

data class Channel(
    val id: String,
    val name: String,
    val displayName: String,
    val logoUrl: String?,
    val pageUrl: String,
    val streamUrl: String,
    val category: ChannelCategory,
    val sortOrder: Int,
)
