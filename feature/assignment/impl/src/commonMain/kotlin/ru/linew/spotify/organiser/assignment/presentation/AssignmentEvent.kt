package ru.linew.spotify.organiser.assignment.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action

internal sealed interface AssignmentEvent {
    data class Assign(val action: Action) : AssignmentEvent
    data object Retry : AssignmentEvent
}
