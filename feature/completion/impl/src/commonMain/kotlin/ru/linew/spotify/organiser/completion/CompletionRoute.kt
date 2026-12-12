package ru.linew.spotify.organiser.completion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

object CompletionRoute : CompletionEntry {
    @Composable
    override fun Content(store: ReviewStore, animateUndo: (() -> Unit) -> Unit) {
        val model = viewModel { CompletionViewModel(store) }
        val state by model.state.collectAsStateWithLifecycle()

        CompletionScreen({ animateUndo(model::undo) }, model::restart, state.enabled)
    }
}
