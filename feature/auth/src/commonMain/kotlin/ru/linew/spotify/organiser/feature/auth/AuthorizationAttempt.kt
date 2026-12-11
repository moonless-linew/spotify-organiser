package ru.linew.spotify.organiser.feature.auth

import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

internal class AuthorizationAttempt(val state: String, val verifier: String) {
    val deadline = TimeSource.Monotonic.markNow() + 10.minutes
}
