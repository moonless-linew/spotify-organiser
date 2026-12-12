package ru.linew.spotify.organiser.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import ru.linew.spotify.organiser.feature.auth.AuthState
import ru.linew.spotify.organiser.feature.auth.SpotifyLoginScreen
import ru.linew.spotify.organiser.navigation.ReviewHome
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.exampleTracks
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.ui.theme.SpotifyOrganiserTheme

fun reviewDemoController(): UIViewController = ComposeUIViewController {
    var signedIn by remember { mutableStateOf(true) }
    if (!signedIn) {
        SpotifyOrganiserTheme {
            SpotifyLoginScreen(AuthState()) { signedIn = true }
        }
        return@ComposeUIViewController
    }
    val store = remember {
        val tracks = exampleTracks + listOf(
            exampleTracks.first().copy(id = "demo-long", title = "Live at the Village Vanguard — Evening Session"),
            exampleTracks.last().copy(id = "demo-short", title = "Encore")
        )
        ReviewStore(LocalReviewSettings({ null }, {}), initialTracks = tracks)
    }
    ReviewHome(store) {
        signedIn = false
        true
    }
}
