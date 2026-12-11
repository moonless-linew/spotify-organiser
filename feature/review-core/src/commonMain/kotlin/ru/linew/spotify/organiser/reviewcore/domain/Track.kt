package ru.linew.spotify.organiser.reviewcore.domain

data class Track(
    val title: String,
    val artist: String,
    val duration: String,
    val id: String,
    val genre: String? = null,
    val coverUrl: String? = null,
    val sampleCover: String? = null,
    val addedAt: Long? = null
)
