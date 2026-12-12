package ru.linew.spotify.organiser.review.presentation

import ru.linew.spotify.organiser.strings.UiText

data class PlaybackState(
    val available: Boolean = false,
    val pendingId: String? = null,
    val playingId: String? = null,
    val error: UiText? = null,
)
