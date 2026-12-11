package ru.linew.spotify.organiser.feature.onboarding

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class OnboardingStore(completed: Boolean, private val saveCompletion: () -> Unit) {
    private val mutableCompleted = MutableStateFlow(completed)
    val isCompleted = mutableCompleted.asStateFlow()

    fun finish() {
        if (mutableCompleted.value) return
        saveCompletion()
        mutableCompleted.value = true
    }
}
