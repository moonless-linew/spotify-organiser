package ru.linew.spotify.organiser.assignment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.AssignGesture
import ru.linew.spotify.organiser.reviewcore.presentation.AssignmentStore

internal class AssignmentViewModel(private val direction: Direction, private val store: AssignmentStore) : ViewModel() {
    val state = store.state.mapState(viewModelScope) {
        AssignmentUiMapper.from(it, direction)
    }

    init { viewModelScope.launch { store.loadPlaylists() } }

    fun onEvent(event: AssignmentEvent) {
        when (event) {
            is AssignmentEvent.Assign -> viewModelScope.launch {
                store.updateGesture(AssignGesture(direction, event.action))
            }
            AssignmentEvent.Retry -> viewModelScope.launch { store.loadPlaylists(refresh = true) }
        }
    }
}
