package ru.linew.spotify.organiser.feature.auth

import ru.linew.spotify.organiser.strings.UiText

data class AuthState(
    val signedIn: Boolean = false,
    val exchanging: Boolean = false,
    val error: UiText? = null,
    val restoring: Boolean = false,
)
