package com.hassan.livetv.data.remote

import com.hassan.livetv.data.model.ChannelCategory

object CategoryMapper {

    private val sportsKeywords = setOf(
        "sports", "sport", "cricket", "ptv sports", "ten sports", "geo super",
        "dsport", "star sports", "sony sports", "espn", "psl"
    )
    private val newsKeywords = setOf(
        "news", "geo news", "ary news", "samaa", "bol news", "dunya",
        "express news", "hum news", "aaj", "92 news", "24 news", "city42",
        "capital tv", "public news", "such tv", "parliament"
    )
    private val entertainmentKeywords = setOf(
        "entertainment", "hum tv", "ary digital", "geo entertainment", "urdu 1",
        "express entertainment", "drama", "a plus", "eight", "aplus", "tv one",
        "oxigen", "prime", "apna", "rohi"
    )
    private val moviesKeywords = setOf(
        "movies", "movie", "action", "cinema", "films", "film", "oxm", "zee cinema",
        "b4u movies", "b4u"
    )
    private val kidsKeywords = setOf(
        "kids", "cartoon", "nick", "nickelodeon", "disney", "discovery kids",
        "tooniverse", "animax"
    )
    private val documentaryKeywords = setOf(
        "documentary", "discovery", "national geographic", "nat geo", "history",
        "animal planet", "ngc"
    )
    private val religiousKeywords = setOf(
        "quran", "islamic", "madani", "noor", "hidayat", "allah", "muslim",
        "peace", "deen", "qtv", "rohani"
    )
    private val musicKeywords = setOf(
        "music", "mtv", "beat", "bollywood", "ary music", "eye tv", "kookoo tv"
    )

    fun categorize(channelName: String, channelId: String): ChannelCategory {
        val lower = channelName.lowercase()
        return when {
            sportsKeywords.any { lower.contains(it) } -> ChannelCategory.SPORTS
            newsKeywords.any { lower.contains(it) } -> ChannelCategory.NEWS
            entertainmentKeywords.any { lower.contains(it) } -> ChannelCategory.ENTERTAINMENT
            moviesKeywords.any { lower.contains(it) } -> ChannelCategory.MOVIES
            kidsKeywords.any { lower.contains(it) } -> ChannelCategory.KIDS
            documentaryKeywords.any { lower.contains(it) } -> ChannelCategory.DOCUMENTARY
            religiousKeywords.any { lower.contains(it) } -> ChannelCategory.RELIGIOUS
            musicKeywords.any { lower.contains(it) } -> ChannelCategory.MUSIC
            else -> ChannelCategory.OTHER
        }
    }
}
