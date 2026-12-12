package ru.linew.spotify.organiser.gestures

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture

internal class GesturesViewModel(private val store: ReviewStore) : ViewModel() {
    val state = store.state.mapState(viewModelScope) { GesturesUiMapper.from(it.settings) }

    fun toggle(direction: Direction) {
        viewModelScope.launch { store.dispatch(ToggleGesture(direction)) }
    }
}
