package ru.linew.spotify.organiser.gestures.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction

internal sealed interface GesturesEvent {
    data class Toggle(val direction: Direction) : GesturesEvent
}
