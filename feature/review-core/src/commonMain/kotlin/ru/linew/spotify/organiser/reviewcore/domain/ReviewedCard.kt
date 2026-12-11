package ru.linew.spotify.organiser.reviewcore.domain

data class ReviewedCard(val gestures: Map<Action, Direction?>, val exit: SwipeVector)
