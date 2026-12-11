package ru.linew.spotify.organiser.feature.greetings.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.linew.spotify.organiser.feature.greetings.domain.GetGreeting

internal class GreetingStore(private val getGreeting: GetGreeting) {
    private val mutableState = MutableStateFlow(GreetingState())
    val state = mutableState.asStateFlow()

    fun accept(intent: GreetingIntent) {
        when (intent) {
            is GreetingOpened -> mutableState.value = GreetingState(getGreeting(intent.platform))
        }
    }
}
