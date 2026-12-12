package ru.linew.spotify.organiser.feature.auth.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore
import ru.linew.spotify.organiser.feature.auth.presentation.SpotifyLoginEvent
import ru.linew.spotify.organiser.feature.auth.presentation.SpotifyLoginViewModel

@Composable
fun SpotifyLoginRoute(auth: SpotifyAuthStore, openLogin: (String) -> Unit) {
    val model = viewModel { SpotifyLoginViewModel(auth) }

    val state by model.state.collectAsStateWithLifecycle()
    SpotifyLoginScreen(state) { model.onEvent(SpotifyLoginEvent.Begin)?.let { openLogin(it.url) } }
}
