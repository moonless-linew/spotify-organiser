package ru.linew.spotify.organiser.assignment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.AssignGesture
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

internal class AssignmentViewModel(private val direction: Direction, private val store: ReviewStore) : ViewModel() {
    val state = store.state.mapState(viewModelScope) {
        AssignmentUiMapper.from(it, direction)
    }

    init { viewModelScope.launch { store.loadPlaylists() } }

    fun assign(action: Action) {
        viewModelScope.launch { store.dispatch(AssignGesture(direction, action)) }
    }

    fun retry() { viewModelScope.launch { store.loadPlaylists(refresh = true) } }
}
