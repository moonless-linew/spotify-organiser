package ru.linew.spotify.organiser.feature.details.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class DetailsStore {
    private val mutableState = MutableStateFlow(DetailsState())
    val state = mutableState.asStateFlow()

    fun accept(intent: DetailsIntent) {
        when (intent) {
            is DetailsOpened -> mutableState.value = DetailsState(intent.platform)
        }
    }
}
