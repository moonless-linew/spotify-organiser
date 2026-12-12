package ru.linew.spotify.organiser.feature.auth.presentation

internal sealed interface SpotifyLoginEvent {
    data object Begin : SpotifyLoginEvent
}

internal data class OpenLogin(val url: String)
