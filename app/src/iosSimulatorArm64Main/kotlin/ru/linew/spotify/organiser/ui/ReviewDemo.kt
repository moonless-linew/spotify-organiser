package ru.linew.spotify.organiser.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import ru.linew.spotify.organiser.feature.auth.presentation.LoginState
import ru.linew.spotify.organiser.feature.auth.ui.SpotifyLoginScreen
import ru.linew.spotify.organiser.fixtures.ReviewFixtures
import ru.linew.spotify.organiser.fixtures.ReviewFixtures.exampleTracks
import ru.linew.spotify.organiser.navigation.ReviewHome
import ru.linew.spotify.organiser.reviewcore.presentation.DefaultReviewStore
import ru.linew.spotify.organiser.ui.theme.SpotifyOrganiserTheme

fun reviewDemoController(): UIViewController = ComposeUIViewController {
    var signedIn by remember { mutableStateOf(true) }
    if (!signedIn) {
        SpotifyOrganiserTheme {
            SpotifyLoginScreen(LoginState()) { signedIn = true }
        }
        return@ComposeUIViewController
    }
    val store = remember {
        val tracks = exampleTracks + listOf(
            exampleTracks.first().copy(id = DemoCard.LONG_ID, title = DemoCard.LONG_TITLE),
            exampleTracks.last().copy(id = DemoCard.SHORT_ID, title = DemoCard.SHORT_TITLE)
        )
        DefaultReviewStore(ReviewFixtures.preferences(), initialTracks = tracks)
    }
    ReviewHome(store) {
        signedIn = false
        true
    }
}

private object DemoCard {
    const val LONG_ID = "demo-long"
    const val LONG_TITLE = "Live at the Village Vanguard — Evening Session"
    const val SHORT_ID = "demo-short"
    const val SHORT_TITLE = "Encore"
}
