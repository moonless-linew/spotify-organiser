package ru.linew.spotify.organiser.completion

import androidx.lifecycle.ViewModel
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview

class CompletionViewModel(private val store: ReviewStore) : ViewModel() {
    fun undo() = store.dispatch(UndoReview)
    fun restart() = store.dispatch(RestartReview)
}
