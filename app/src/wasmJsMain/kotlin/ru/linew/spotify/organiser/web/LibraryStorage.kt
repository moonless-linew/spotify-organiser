@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.linew.spotify.organiser.web

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

@JsFun("(id, ok, fail) => window.organiser.readLibrary(id).then(ok, fail)")
private external fun readLibrary(id: String, ok: (String?) -> Unit, fail: () -> Unit)

@JsFun("(id, value, ok, fail) => window.organiser.saveLibrary(id, value).then(ok, fail)")
private external fun saveLibrary(id: String, value: String, ok: () -> Unit, fail: () -> Unit)

internal suspend fun loadLibrary(id: String): String? = suspendCoroutine { result ->
    readLibrary(id, result::resume) {
        result.resumeWithException(IllegalStateException("Could not read the saved collection"))
    }
}

internal suspend fun storeLibrary(id: String, value: String): Unit = suspendCoroutine { result ->
    saveLibrary(id, value, { result.resume(Unit) }) {
        result.resumeWithException(IllegalStateException("Could not save the collection"))
    }
}
