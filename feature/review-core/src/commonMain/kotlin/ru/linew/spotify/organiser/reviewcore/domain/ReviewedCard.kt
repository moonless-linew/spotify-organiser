package ru.linew.spotify.organiser.reviewcore.domain

data class ReviewedCard(
    val gestures: Map<Action, Direction?>,
    val exit: SwipeVector,
    val track: Track? = null,
    val changes: Map<Action, Boolean> = emptyMap(),
    val pending: Boolean = false,
    val undoing: Boolean = false
)
