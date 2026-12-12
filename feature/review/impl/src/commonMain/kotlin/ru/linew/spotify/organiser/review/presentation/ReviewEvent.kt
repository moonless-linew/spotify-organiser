package ru.linew.spotify.organiser.review.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.Track

sealed interface ReviewEvent {
    data class Swipe(val direction: Direction, val exit: SwipeVector) : ReviewEvent
    data object Hold : ReviewEvent
    data object Apply : ReviewEvent
    data object Cancel : ReviewEvent
    data object Undo : ReviewEvent
    data object RetryLibrary : ReviewEvent
    data object RetryWrite : ReviewEvent
    data class Playback(val track: Track, val playing: Boolean) : ReviewEvent
    data object DismissPlaybackError : ReviewEvent
}
