package ru.linew.spotify.organiser.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5_000L

fun <T, R> StateFlow<T>.mapState(scope: CoroutineScope, transform: (T) -> R): StateFlow<R> =
    map { transform(it) }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
        transform(value),
    )

fun <T, U, R> StateFlow<T>.combineState(
    other: StateFlow<U>,
    scope: CoroutineScope,
    transform: (T, U) -> R,
): StateFlow<R> = combineState(other, scope, { it }, transform)

fun <T, U, V, R> StateFlow<T>.combineState(
    other: StateFlow<U>,
    scope: CoroutineScope,
    mapSource: (T) -> V,
    transform: (V, U) -> R,
): StateFlow<R> = map { mapSource(it) }
    .combine(other) { first, second -> transform(first, second) }
    .stateIn(
        scope,
        SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
        transform(mapSource(value), other.value)
    )
