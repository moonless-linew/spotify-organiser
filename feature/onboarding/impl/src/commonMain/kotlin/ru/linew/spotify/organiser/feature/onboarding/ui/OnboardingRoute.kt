package ru.linew.spotify.organiser.feature.onboarding.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.feature.onboarding.OnboardingStore
import ru.linew.spotify.organiser.feature.onboarding.presentation.OnboardingEvent
import ru.linew.spotify.organiser.feature.onboarding.presentation.OnboardingViewModel

@Composable
fun OnboardingRoute(store: OnboardingStore) {
    val model = viewModel { OnboardingViewModel(store) }

    val state by model.state.collectAsStateWithLifecycle()
    OnboardingScreen(state.page, { model.onEvent(OnboardingEvent.PageSettled(it)) }) {
        model.onEvent(OnboardingEvent.Finish)
    }
}
