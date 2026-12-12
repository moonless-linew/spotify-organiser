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
        var mappings = 0
        val state = history.combineState(failure, backgroundScope, {
            mappings++
            it.isNotEmpty()
        }) { canReset, failed -> canReset to failed }

        assertEquals(true to false, state.value)
        val events = mutableListOf<Pair<Boolean, Boolean>>()
        backgroundScope.launch { state.collect { events.add(it) } }
        runCurrent()

        val before = mappings
        failure.value = true
        runCurrent()
        assertEquals(before, mappings)

        history.value = emptyList()
        runCurrent()

        assertEquals(listOf(true to false, true to true, false to true), events)
    }
}
