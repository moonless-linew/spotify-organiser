package ru.linew.spotify.organiser.gestures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.assignment.AssignmentEntry
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

object GesturesRoute : GesturesEntry {
    @Composable
    override fun Content(store: ReviewStore, assignment: AssignmentEntry) {
        val model = viewModel { GesturesViewModel(store) }
        val state by model.state.collectAsStateWithLifecycle()
        var editing by rememberSaveable { mutableStateOf<String?>(null) }

        GesturesScreen(state, { editing = it.name }, model::toggle)

        editing?.let { name ->
            assignment.Content(store, Direction.valueOf(name)) { editing = null }
        }
    }
}
