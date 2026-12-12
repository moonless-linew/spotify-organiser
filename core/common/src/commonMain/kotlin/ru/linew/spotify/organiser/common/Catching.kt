package ru.linew.spotify.organiser.common

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

inline fun <T> tryCatching(block: () -> T): Result<T> = runCatching(block)

suspend inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    runCatching(block).onFailure { currentCoroutineContext().ensureActive() }
