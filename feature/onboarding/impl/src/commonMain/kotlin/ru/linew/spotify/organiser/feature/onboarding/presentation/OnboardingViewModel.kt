package ru.linew.spotify.organiser.feature.onboarding.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.linew.spotify.organiser.feature.onboarding.OnboardingStore

internal class OnboardingViewModel(private val onboarding: OnboardingStore) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    fun onEvent(event: OnboardingEvent) {
        when (event) {
            is OnboardingEvent.PageSettled -> _state.value = OnboardingState(page = event.index)
            OnboardingEvent.Finish -> onboarding.finish()
        }
    }
}
