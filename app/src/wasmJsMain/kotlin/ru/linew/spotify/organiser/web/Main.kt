@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.linew.spotify.organiser.web

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import ru.linew.spotify.organiser.di.AppGraph
import ru.linew.spotify.organiser.di.HistoryStorage
import ru.linew.spotify.organiser.di.PlatformSession
import ru.linew.spotify.organiser.navigation.App
import ru.linew.spotify.organiser.reviewcore.data.LocalLikedTracks
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

@JsFun("() => window.organiser.redirectUri")
private external fun redirectUri(): String

@JsFun("(key) => localStorage.getItem('spotify-organiser/' + key)")
private external fun read(key: String): String?

@JsFun("(key, value) => localStorage.setItem('spotify-organiser/' + key, value)")
private external fun write(key: String, value: String)

@JsFun("(ok, fail) => window.organiser.readSession().then(ok, fail)")
private external fun readSession(ok: (String?) -> Unit, fail: () -> Unit)

@JsFun("(value, ok, fail) => window.organiser.writeSession(value).then(ok, fail)")
private external fun saveSession(value: String?, ok: () -> Unit, fail: () -> Unit)

@JsFun("(url, done, closed) => window.organiser.login(url, done, closed)")
private external fun login(url: String, done: (String) -> Unit, closed: () -> Unit)

private suspend fun restore(): String? = suspendCoroutine { continuation ->
    readSession(continuation::resume) {
        continuation.resumeWithException(IllegalStateException("Session storage unavailable"))
    }
}

private suspend fun save(value: String?): Unit = suspendCoroutine { continuation ->
    saveSession(value, { continuation.resume(Unit) }) {
        continuation.resumeWithException(IllegalStateException("Could not save session"))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val graph = AppGraph(
        onboardingCompleted = read("onboarded") == "true",
        session = PlatformSession(redirectUri(), ::restore, ::save),
        readReviewSettings = { read("settings") },
        saveReviewSettings = { write("settings", it) },
        storage = HistoryStorage({ read("history/$it") }, { id, value -> write("history/$id", value) })
            .reviewStorage(LocalLikedTracks(::loadLibrary, ::storeLibrary)),
        saveOnboardingCompletion = { write("onboarded", "true") },
    )
    ComposeViewport(document.body!!) {
        App(graph) { login(it, graph::finishSpotifyLogin, graph::spotifyBrowserClosed) }
        LaunchedEffect(Unit) { document.getElementById("intro")?.remove() }
    }
}
