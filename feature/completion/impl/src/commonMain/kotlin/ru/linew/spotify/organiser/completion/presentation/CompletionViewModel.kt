package ru.linew.spotify.organiser.completion.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview

internal class CompletionViewModel(private val store: ReviewStore) : ViewModel() {
    val state = store.state.mapState(viewModelScope) { CompletionState(enabled = it.canResetHistory) }

    fun onEvent(event: CompletionEvent) {
        when (event) {
            CompletionEvent.Undo -> viewModelScope.launch { store.dispatch(UndoReview) }
            CompletionEvent.Restart -> viewModelScope.launch { store.dispatch(RestartReview) }
        }
    }
}
