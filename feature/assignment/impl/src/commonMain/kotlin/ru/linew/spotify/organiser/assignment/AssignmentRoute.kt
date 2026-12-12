package ru.linew.spotify.organiser.assignment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

object AssignmentRoute : AssignmentEntry {
    @Composable
    override fun Content(store: ReviewStore, direction: Direction, dismiss: () -> Unit) {
        val model = viewModel(key = direction.name) { AssignmentViewModel(direction, store) }
        val state by model.state.collectAsStateWithLifecycle()

        AssignmentScreen(state, model::retry, dismiss) {
            model.assign(it)
            dismiss()
        }
    }
}
