package ru.linew.spotify.organiser.feature.onboarding.presentation

internal sealed interface OnboardingEvent {
    data class PageSettled(val index: Int) : OnboardingEvent
    data object Finish : OnboardingEvent
}
