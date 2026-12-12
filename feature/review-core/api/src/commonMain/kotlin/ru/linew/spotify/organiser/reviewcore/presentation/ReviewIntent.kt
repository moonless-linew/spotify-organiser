package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector

sealed interface ReviewIntent

data class SwipeCard(
    val direction: Direction,
    val exit: SwipeVector = SwipeVector.forDirection(direction)
) : ReviewIntent

data object HoldCard : ReviewIntent

data object ApplySelection : ReviewIntent

data object CancelSelection : ReviewIntent

data object UndoReview : ReviewIntent

data object RestartReview : ReviewIntent

data object RetryLibrary : ReviewIntent

data object RetryReviewWrite : ReviewIntent

sealed interface GestureIntent : ReviewIntent

data class ToggleGesture(val direction: Direction) : GestureIntent

data class AssignGesture(val direction: Direction, val action: Action) : GestureIntent

data class CreateLocalPlaylist(val name: String) : ReviewIntent
