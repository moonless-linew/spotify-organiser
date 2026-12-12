package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.UiText

sealed interface PlaybackResult

data object PlaybackConfirmed : PlaybackResult

data object PlaybackUnconfirmed : PlaybackResult

data class PlaybackFailure(val message: UiText) : PlaybackResult
