package ru.linew.spotify.organiser.common

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class StateFlowsTest {
    @Test
    fun screenStateCombinesCurrentAndSubsequentValuesFromBothSources() = runTest {
        val history = MutableStateFlow(listOf(1))
        val failure = MutableStateFlow(false)
        val state = history.mapState(backgroundScope) { it.isNotEmpty() }
            .combineState(failure, backgroundScope) { canReset, failed -> canReset to failed }

        assertEquals(true to false, state.value)
        val events = mutableListOf<Pair<Boolean, Boolean>>()
        backgroundScope.launch { state.collect { events.add(it) } }
        runCurrent()

        failure.value = true
        runCurrent()
        history.value = emptyList()
        runCurrent()

        assertEquals(listOf(true to false, true to true, false to true), events)
    }
}
