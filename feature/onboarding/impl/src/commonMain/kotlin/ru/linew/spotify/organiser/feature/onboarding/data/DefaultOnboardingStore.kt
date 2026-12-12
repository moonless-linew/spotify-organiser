package ru.linew.spotify.organiser.feature.onboarding.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.linew.spotify.organiser.feature.onboarding.OnboardingStore

class DefaultOnboardingStore(completed: Boolean, private val saveCompletion: () -> Unit) : OnboardingStore {
    private val _isCompleted = MutableStateFlow(completed)
    override val isCompleted = _isCompleted.asStateFlow()

    override fun finish() {
        if (_isCompleted.value) return

        saveCompletion()
        _isCompleted.value = true
    }
}
