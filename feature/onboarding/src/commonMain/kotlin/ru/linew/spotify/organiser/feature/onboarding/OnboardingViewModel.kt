package ru.linew.spotify.organiser.feature.onboarding

import androidx.lifecycle.ViewModel

class OnboardingViewModel(private val onboarding: OnboardingStore) : ViewModel() {
    var page: Int = 0
        private set

    fun pageSettled(index: Int) { page = index }
    fun finish() = onboarding.finish()
}
