package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.ui.geometry.Offset
import ru.linew.spotify.organiser.review.presentation.DeckState

internal data class Departure(val card: DeckState, val vector: Offset, val drag: Offset)
