package ru.linew.spotify.organiser.completion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview

class CompletionViewModel(private val store: ReviewStore) : ViewModel() {
    fun undo() { viewModelScope.launch { store.perform(UndoReview) } }
    fun restart() { viewModelScope.launch { store.perform(RestartReview) } }
}
