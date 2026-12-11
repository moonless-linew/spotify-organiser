package ru.linew.spotify.organiser.gestures

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture

private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5000L

class GesturesViewModel(private val store: ReviewStore) : ViewModel() {
    val settings = store.state.map { it.settings }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
            store.state.value.settings
        )
    fun toggle(direction: Direction) = store.dispatch(ToggleGesture(direction))
}
