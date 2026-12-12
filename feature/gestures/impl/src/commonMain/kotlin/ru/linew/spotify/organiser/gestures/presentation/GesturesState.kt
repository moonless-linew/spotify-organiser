package ru.linew.spotify.organiser.gestures.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.strings.UiText

data class GesturesState(val rows: List<GestureRow> = emptyList()) {
    internal companion object {
        const val GESTURE_TAG_PREFIX = "gesture-"
    }
}

data class GestureRow(val direction: Direction, val label: UiText, val enabled: Boolean)
