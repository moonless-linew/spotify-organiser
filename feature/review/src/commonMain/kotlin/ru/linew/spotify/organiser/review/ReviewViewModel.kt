package ru.linew.spotify.organiser.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewIntent
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

class ReviewViewModel(private val store: ReviewStore) : ViewModel() {
    val state = store.state

    init {
        viewModelScope.launch {
            state.map { it.requestedOffset }.distinctUntilChanged().collect { offset ->
                if (offset != null) store.loadPage(offset)
            }
        }
        viewModelScope.launch { store.loadPlaylists() }
    }

    fun dispatch(intent: ReviewIntent) { viewModelScope.launch { store.perform(intent) } }
}
