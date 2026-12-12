package ru.linew.spotify.organiser.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.di.AppGraph
import ru.linew.spotify.organiser.feature.auth.SpotifyLoginScreen
import ru.linew.spotify.organiser.feature.auth.SpotifyLoginViewModel
import ru.linew.spotify.organiser.feature.onboarding.OnboardingScreen
import ru.linew.spotify.organiser.feature.onboarding.OnboardingViewModel
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.ui.theme.SpotifyOrganiserTheme

@Composable
fun App(graph: AppGraph, openSpotifyLogin: (String) -> Unit) {
    SpotifyOrganiserTheme {
        AppContent(graph, openSpotifyLogin)
    }
}

@Composable
private fun AppContent(graph: AppGraph, openSpotifyLogin: (String) -> Unit) {
    val onboardingCompleted by graph.onboarding.isCompleted.collectAsStateWithLifecycle()
    if (!onboardingCompleted) {
        val model = viewModel { OnboardingViewModel(graph.onboarding) }
        OnboardingScreen(model.page, model::pageSettled, model::finish)
        return
    }
    val login = viewModel { SpotifyLoginViewModel(graph.auth) }
    val authState by login.state.collectAsStateWithLifecycle()
    when {
        authState.restoring -> Surface(Modifier.fillMaxSize()) {}
        authState.signedIn -> SignedInReview(graph.review, graph.koin.get<TrackPlayer>(), login::signOut)
        else -> {
            LaunchedEffect(graph) { graph.review.clearSession() }
            SpotifyLoginScreen(authState) { login.beginLogin()?.let(openSpotifyLogin) }
        }
    }
}

@Composable
fun SignedInReview(review: ReviewStore, player: TrackPlayer? = null, signOut: (suspend () -> Boolean)? = null) {
    ReviewHome(review, player, signOut)
}
