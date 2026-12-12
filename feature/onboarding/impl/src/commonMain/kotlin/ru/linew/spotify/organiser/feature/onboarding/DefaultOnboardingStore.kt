package ru.linew.spotify.organiser.feature.onboarding

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class DefaultOnboardingStore(completed: Boolean, private val saveCompletion: () -> Unit) : OnboardingStore {
    private val _isCompleted = MutableStateFlow(completed)
    override val isCompleted = _isCompleted.asStateFlow()

    override fun finish() {
        if (_isCompleted.value) return

        saveCompletion()
        _isCompleted.value = true
    }
}
