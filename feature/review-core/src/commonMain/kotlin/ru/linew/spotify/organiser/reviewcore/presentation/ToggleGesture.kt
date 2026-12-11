package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction

data class ToggleGesture(val direction: Direction) : ReviewIntent
