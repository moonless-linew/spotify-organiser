package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.ui.geometry.Offset

internal class CardGestureCallbacks(
    val selecting: () -> Boolean,
    val hold: () -> Boolean,
    val onPressChanged: (Boolean) -> Unit,
    val move: (Offset) -> Unit,
    val swipe: (Offset) -> Boolean,
)
