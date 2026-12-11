package ru.linew.spotify.organiser.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.exampleTracks
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

fun reviewDemoController(): UIViewController = ComposeUIViewController {
    val store = remember {
        val tracks = exampleTracks + listOf(
            exampleTracks.first().copy(id = "demo-long", title = "Live at the Village Vanguard — Evening Session"),
            exampleTracks.last().copy(id = "demo-short", title = "Encore")
        )
        ReviewStore(LocalReviewSettings({ null }, {}), initialTracks = tracks)
    }
    ReviewHome(store)
}
