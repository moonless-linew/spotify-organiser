package ru.linew.spotify.organiser

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.linew.spotify.organiser.assignment.presentation.AssignmentUiMapper
import ru.linew.spotify.organiser.assignment.ui.AssignmentScreen
import ru.linew.spotify.organiser.completion.ui.CompletionScreen
import ru.linew.spotify.organiser.feature.auth.presentation.LoginState
import ru.linew.spotify.organiser.feature.auth.ui.SpotifyLoginScreen
import ru.linew.spotify.organiser.feature.onboarding.ui.OnboardingScreen
import ru.linew.spotify.organiser.fixtures.ReviewFixtures
import ru.linew.spotify.organiser.fixtures.ReviewFixtures.exampleTracks
import ru.linew.spotify.organiser.gestures.presentation.GesturesUiMapper
import ru.linew.spotify.organiser.gestures.ui.GesturesScreen
import ru.linew.spotify.organiser.navigation.ReviewHome
import ru.linew.spotify.organiser.playlists.presentation.PlaylistsUiMapper
import ru.linew.spotify.organiser.playlists.ui.PlaylistsScreen
import ru.linew.spotify.organiser.review.presentation.ReviewUiMapper
import ru.linew.spotify.organiser.review.presentation.ReviewUiState
import ru.linew.spotify.organiser.review.ui.ReviewScreen
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.presentation.CardDeck
import ru.linew.spotify.organiser.reviewcore.presentation.DefaultReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewGestures
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.settings.presentation.SettingsState
import ru.linew.spotify.organiser.settings.ui.SettingsScreen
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
private fun SpotifySignIn() = PreviewFrame { SpotifyLoginScreen(LoginState()) {} }

@ScreenPreview
@Composable
private fun SpotifySigningIn() = PreviewFrame { SpotifyLoginScreen(LoginState(exchanging = true)) {} }

@ScreenPreview
@Composable
private fun SpotifySignInError() = PreviewFrame {
    SpotifyLoginScreen(LoginState(error = ResourceText(Res.string.login_failed))) {}
}

@Composable
private fun ReviewFrame(content: @Composable () -> Unit) {
    ReviewTheme { Surface(Modifier.fillMaxSize(), content = content) }
}

@ScreenPreview
@Composable
private fun Deck() = ReviewFrame {
    val store = remember { DefaultReviewStore(ReviewFixtures.preferences(), initialTracks = exampleTracks) }
    ReviewHome(store)
}

@ScreenPreview
@Composable
private fun MultipleActions() = ReviewFrame {
    val review = ReviewState(
        deck = CardDeck(exampleTracks),
        gestures = ReviewGestures(
            selection = mapOf(
                LocalPlaylist(ReviewFixtures.DRIVING) to Direction.East,
                RemoveLike to Direction.South,
            )
        ),
    ).withSettings(ReviewFixtures.settings)
    ReviewScreen(ReviewUiState(deck = ReviewUiMapper.deck(review)), {}) {}
}

@ScreenPreview
@Composable
private fun Gestures() = ReviewFrame {
    GesturesScreen(GesturesUiMapper.from(ReviewFixtures.settings), {}, {})
}

@ScreenPreview
@Composable
private fun Assignment() = ReviewFrame {
    val state = AssignmentUiMapper.from(ReviewState().withSettings(ReviewFixtures.settings), Direction.East)
    AssignmentScreen(state, {}) {}
}

@ScreenPreview
@Composable
private fun Playlists() = ReviewFrame {
    val state = PlaylistsUiMapper.from(ReviewState().withSettings(ReviewFixtures.settings))
    PlaylistsScreen(state, {}, {}, {}, {})
}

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
    SettingsScreen(SettingsState(canReset = true)) {}
}
