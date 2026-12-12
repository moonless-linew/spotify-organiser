package ru.linew.spotify.organiser.assignment

import androidx.compose.runtime.Composable
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.AssignmentStore

interface AssignmentEntry {
    @Composable
    fun Content(store: AssignmentStore, direction: Direction, dismiss: () -> Unit)
}
