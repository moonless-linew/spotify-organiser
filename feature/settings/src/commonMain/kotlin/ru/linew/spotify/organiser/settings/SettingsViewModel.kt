package ru.linew.spotify.organiser.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

class SettingsViewModel(private val store: ReviewStore) : ViewModel() {
    val state = store.state
    private val failure = MutableStateFlow(false)
    val failed = failure.asStateFlow()

    fun reset() {
        viewModelScope.launch {
            try {
                if (state.value.canResetHistory) store.perform(RestartReview)
                failure.value = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failure.value = true
            }
        }
    }
}
