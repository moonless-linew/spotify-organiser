package ru.linew.spotify.organiser.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame

class CatchingTest {
    @Test
    fun activeCoroutineKeepsTheResultAndOriginalFailure() = runTest {
        val failure = IllegalStateException("Unavailable")

        assertEquals(42, runCatchingCancellable { 42 }.getOrThrow())
        assertSame(failure, runCatchingCancellable { throw failure }.exceptionOrNull())
        assertSame(failure, tryCatching { throw failure }.exceptionOrNull())
    }

    @Test
    fun cancelledCoroutineDoesNotReportAnOrdinaryFailure() = runTest {
        var reported = false

        assertFailsWith<CancellationException> {
            coroutineScope {
                runCatchingCancellable {
                    cancel()
                    error("Interrupted read")
                }.onFailure { reported = true }
            }
        }

        assertFalse(reported)
    }
}
