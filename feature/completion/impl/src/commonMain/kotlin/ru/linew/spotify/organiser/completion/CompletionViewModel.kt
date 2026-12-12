package ru.linew.spotify.organiser.completion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview

internal data class CompletionState(val enabled: Boolean = false)

internal class CompletionViewModel(private val store: ReviewStore) : ViewModel() {
    val state = store.state.mapState(viewModelScope) { CompletionState(enabled = it.canResetHistory) }

    fun undo() { viewModelScope.launch { store.dispatch(UndoReview) } }
    fun restart() { viewModelScope.launch { store.dispatch(RestartReview) } }
}
