package ru.linew.spotify.organiser.assignment.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.assignment.AssignmentEntry
import ru.linew.spotify.organiser.assignment.presentation.AssignmentEvent
import ru.linew.spotify.organiser.assignment.presentation.AssignmentViewModel
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.AssignmentStore

object AssignmentRoute : AssignmentEntry {
    @Composable
    override fun Content(store: AssignmentStore, direction: Direction, dismiss: () -> Unit) {
        val model = viewModel(key = direction.name) { AssignmentViewModel(direction, store) }
        val state by model.state.collectAsStateWithLifecycle()

        AssignmentScreen(state, { model.onEvent(AssignmentEvent.Retry) }, dismiss) {
            model.onEvent(AssignmentEvent.Assign(it))
            dismiss()
        }
    }
}
