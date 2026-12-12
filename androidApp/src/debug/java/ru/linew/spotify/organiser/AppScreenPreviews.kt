package ru.linew.spotify.organiser

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.linew.spotify.organiser.assignment.AssignmentScreen
import ru.linew.spotify.organiser.completion.CompletionScreen
import ru.linew.spotify.organiser.feature.auth.AuthState
import ru.linew.spotify.organiser.feature.auth.SpotifyLoginScreen
import ru.linew.spotify.organiser.feature.onboarding.OnboardingScreen
import ru.linew.spotify.organiser.gestures.GesturesScreen
import ru.linew.spotify.organiser.navigation.ReviewHome
import ru.linew.spotify.organiser.playlists.PlaylistsScreen
import ru.linew.spotify.organiser.playlists.playlistsState
import ru.linew.spotify.organiser.review.ReviewScreen
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.exampleTracks
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.login_failed
import ru.linew.spotify.organiser.ui.theme.ReviewTheme
import ru.linew.spotify.organiser.ui.theme.SpotifyOrganiserTheme

@Preview(group = "Light", uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 360, heightDp = 720)
@Preview(group = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 720)
private annotation class ScreenPreview

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    SpotifyOrganiserTheme(dynamicColor = false) {
        Surface(Modifier.fillMaxSize(), content = content)
    }
}

@ScreenPreview
@Composable
private fun IntroducePlaylists() = PreviewFrame { OnboardingScreen(initialPage = 0) {} }

@ScreenPreview
@Composable
private fun ReviewLikedTracks() = PreviewFrame { OnboardingScreen(initialPage = 1) {} }

@ScreenPreview
@Composable
private fun KeepOrRemove() = PreviewFrame { OnboardingScreen(initialPage = 2) {} }

@ScreenPreview
@Composable
private fun SortIntoPlaylists() = PreviewFrame { OnboardingScreen(initialPage = 3) {} }

@ScreenPreview
@Composable
private fun ConfigureSwipes() = PreviewFrame { OnboardingScreen(initialPage = 4) {} }

@ScreenPreview
@Composable
private fun SpotifySignIn() = PreviewFrame { SpotifyLoginScreen(AuthState()) {} }

@ScreenPreview
@Composable
private fun SpotifySigningIn() = PreviewFrame { SpotifyLoginScreen(AuthState(exchanging = true)) {} }

@ScreenPreview
@Composable
private fun SpotifySignInError() = PreviewFrame {
    SpotifyLoginScreen(AuthState(error = ResourceText(Res.string.login_failed))) {}
}

@Composable
private fun ReviewFrame(content: @Composable () -> Unit) {
    ReviewTheme { Surface(Modifier.fillMaxSize(), content = content) }
}

@ScreenPreview
@Composable
private fun Deck() = ReviewFrame {
    val store = remember { ReviewStore(LocalReviewSettings({ null }, {}), initialTracks = exampleTracks) }
    ReviewHome(store)
}

@ScreenPreview
@Composable
private fun MultipleActions() = ReviewFrame {
    ReviewScreen(
        ReviewState(
            tracks = exampleTracks,
            selectedGestures = mapOf(LocalPlaylist("В дороге") to Direction.East, RemoveLike to Direction.South)
        ),
        {
        }
    ) {}
}

@ScreenPreview
@Composable
private fun Gestures() = ReviewFrame { GesturesScreen(ReviewSettings.initial(), {}, {}) }

@ScreenPreview
@Composable
private fun Assignment() = ReviewFrame {
    AssignmentScreen(
        Direction.East,
        ru.linew.spotify.organiser.assignment.AssignmentState(
            ReviewSettings.initial(),
            false,
            null
        ),
        {
        }
    ) {}
}

@ScreenPreview
@Composable
private fun Playlists() = ReviewFrame { PlaylistsScreen(ReviewState().playlistsState(), null, {}, {}, {}, {}) }

@ScreenPreview
@Composable
private fun Complete() = ReviewFrame { CompletionScreen({}, {}) }

@Preview(widthDp = 1194, heightDp = 834)
@Composable
private fun TabletDeck() = Deck()

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun LandscapePhoneDeck() = Deck()

@ScreenPreview
@Composable
private fun Settings() = ReviewFrame {
    ru.linew.spotify.organiser.settings.SettingsScreen(canReset = true, failed = false) {}
}
