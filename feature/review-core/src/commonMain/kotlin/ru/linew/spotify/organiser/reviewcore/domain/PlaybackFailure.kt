package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.UiText

data class PlaybackFailure(val message: UiText) : PlaybackResult
