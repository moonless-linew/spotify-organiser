package ru.linew.spotify.organiser.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.common.mapState

@Composable
fun SpotifyLoginRoute(auth: SpotifyAuthStore, openLogin: (String) -> Unit) {
    val model = viewModel { SpotifyLoginViewModel(auth) }

    val state by model.state.collectAsStateWithLifecycle()
    SpotifyLoginScreen(state) { model.beginLogin()?.let(openLogin) }
}

internal class SpotifyLoginViewModel(private val auth: SpotifyAuthStore) : ViewModel() {
    val state = auth.state.mapState(viewModelScope) { LoginState(exchanging = it.exchanging, error = it.error) }

    fun beginLogin() = auth.begin()
}
