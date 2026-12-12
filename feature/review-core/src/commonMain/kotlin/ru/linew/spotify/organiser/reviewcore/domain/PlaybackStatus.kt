package ru.linew.spotify.organiser.reviewcore.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class PlaybackStatus(
    val playingId: String?,
    val refreshAfter: Duration = 5.seconds,
    val confirmed: Boolean = true,
    val originalId: String? = null,
)
