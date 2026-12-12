package ru.linew.spotify.organiser.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Composable
fun OnboardingRoute(store: OnboardingStore) {
    val model = viewModel { OnboardingViewModel(store) }

    val state by model.state.collectAsStateWithLifecycle()
    OnboardingScreen(state.page, model::pageSettled, model::finish)
}

internal data class OnboardingState(val page: Int = 0)

internal class OnboardingViewModel(private val onboarding: OnboardingStore) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    fun pageSettled(index: Int) {
        _state.value = OnboardingState(page = index)
    }

    fun finish() = onboarding.finish()
}
