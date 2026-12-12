package ru.linew.spotify.organiser.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.linew.spotify.organiser.di.AppGraph
import ru.linew.spotify.organiser.di.HistoryStorage
import ru.linew.spotify.organiser.di.PlatformSession
import ru.linew.spotify.organiser.navigation.App
import ru.linew.spotify.organiser.ui.icons.appLogoPainter

fun main() = application {
    val storage = remember { DesktopStorage() }
    val graph = remember {
        AppGraph(
            onboardingCompleted = storage.read("onboarded") == "true",
            session = PlatformSession(
                DESKTOP_REDIRECT,
                { withContext(Dispatchers.IO) { storage.readSession() } },
                { withContext(Dispatchers.IO) { storage.writeSession(it) } },
            ),
            readReviewSettings = { storage.read("settings") },
            saveReviewSettings = { storage.write("settings", it) },
            storage = HistoryStorage(
                { storage.read("history/$it") },
                { id, value -> storage.write("history/$id", value) }
            ).reviewStorage(),
            saveOnboardingCompletion = { storage.write("onboarded", "true") },
        )
    }
    val login = remember { DesktopLogin(graph) }
    DisposableEffect(graph) {
        onDispose {
            login.close()
            graph.close()
        }
    }
    Window(
        ::exitApplication,
        title = "Spotify Organiser",
        icon = appLogoPainter(),
        state = rememberWindowState(width = 1194.dp, height = 834.dp)
    ) {
        App(graph, login::open)
    }
}
