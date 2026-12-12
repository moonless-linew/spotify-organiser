package ru.linew.spotify.organiser.gestures.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.reviewcore.presentation.GestureStore
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture

internal class GesturesViewModel(private val store: GestureStore) : ViewModel() {
    val state = store.state.mapState(viewModelScope) { GesturesUiMapper.from(it.settings) }

    fun onEvent(event: GesturesEvent) {
        when (event) {
            is GesturesEvent.Toggle -> viewModelScope.launch { store.updateGesture(ToggleGesture(event.direction)) }
        }
    }
}
