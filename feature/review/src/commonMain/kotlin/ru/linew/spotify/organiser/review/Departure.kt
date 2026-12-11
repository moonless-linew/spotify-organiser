package ru.linew.spotify.organiser.review

import androidx.compose.ui.geometry.Offset
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState

internal data class Departure(val card: ReviewState, val vector: Offset, val drag: Offset)
