package ru.linew.spotify.organiser.assignment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.AssignGesture
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5000L

class AssignmentViewModel(private val direction: Direction, private val store: ReviewStore) : ViewModel() {
    private fun ReviewState.assignment() = AssignmentState(settings, playlistsLoading, playlistsError)
    val state = store.state.map { it.assignment() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
            store.state.value.assignment()
        )

    init { viewModelScope.launch { store.loadPlaylists() } }

    fun assign(action: Action) = store.dispatch(AssignGesture(direction, action))
    fun retry() { viewModelScope.launch { store.loadPlaylists(refresh = true) } }
}
