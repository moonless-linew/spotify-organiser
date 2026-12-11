package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector

data class SwipeCard(
    val direction: Direction,
    val exit: SwipeVector = SwipeVector.forDirection(
        direction
    )
) : ReviewIntent
