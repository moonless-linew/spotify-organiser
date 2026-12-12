package ru.linew.spotify.organiser.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore

internal class SpotifyLoginViewModel(private val auth: SpotifyAuthStore) : ViewModel() {
    val state = auth.state.mapState(viewModelScope) { LoginState(exchanging = it.exchanging, error = it.error) }

    fun onEvent(event: SpotifyLoginEvent): OpenLogin? = when (event) {
        SpotifyLoginEvent.Begin -> auth.begin()?.let(::OpenLogin)
    }
}
