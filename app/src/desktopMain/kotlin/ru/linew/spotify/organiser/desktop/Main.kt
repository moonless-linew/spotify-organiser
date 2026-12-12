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
            onboardingCompleted = storage.read(HistoryStorage.ONBOARDED) == HistoryStorage.COMPLETED,
            session = PlatformSession(
                DesktopLogin.DESKTOP_REDIRECT,
                { withContext(Dispatchers.IO) { storage.readSession() } },
                { withContext(Dispatchers.IO) { storage.writeSession(it) } },
            ),
            readReviewSettings = { storage.read(HistoryStorage.SETTINGS) },
            saveReviewSettings = { storage.write(HistoryStorage.SETTINGS, it) },
            storage = HistoryStorage(
                { storage.read(HistoryStorage.HISTORY_PREFIX + it) },
                { id, value -> storage.write(HistoryStorage.HISTORY_PREFIX + id, value) },
                storage.historyRows(),
            ).reviewStorage(),
            saveOnboardingCompletion = { storage.write(HistoryStorage.ONBOARDED, HistoryStorage.COMPLETED) },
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
        title = DesktopWindow.TITLE,
        icon = appLogoPainter(),
        state = rememberWindowState(width = 1194.dp, height = 834.dp)
    ) {
        App(graph, login::open)
    }
}

private object DesktopWindow {
    const val TITLE = "Spotify Organiser"
}
