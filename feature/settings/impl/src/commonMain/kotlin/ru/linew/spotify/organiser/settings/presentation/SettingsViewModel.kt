package ru.linew.spotify.organiser.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.combineState
import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

internal class SettingsViewModel(private val store: ReviewStore) : ViewModel() {
    private val _failed = MutableStateFlow(false)
    val state = store.state.combineState(_failed, viewModelScope) { review, failed ->
        SettingsState(canReset = review.canResetHistory, failed = failed)
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            SettingsEvent.Reset -> reset()
        }
    }

    private fun reset() {
        viewModelScope.launch {
            _failed.value = runCatchingCancellable {
                if (store.state.value.canResetHistory) store.dispatch(RestartReview)
            }.isFailure
        }
    }
}
