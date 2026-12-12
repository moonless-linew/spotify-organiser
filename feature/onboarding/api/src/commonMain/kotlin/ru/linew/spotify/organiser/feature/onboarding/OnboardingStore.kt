package ru.linew.spotify.organiser.feature.onboarding

import kotlinx.coroutines.flow.StateFlow

interface OnboardingStore {
    val isCompleted: StateFlow<Boolean>

    fun finish()
}
