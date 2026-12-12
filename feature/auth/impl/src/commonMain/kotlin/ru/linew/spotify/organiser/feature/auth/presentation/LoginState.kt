package ru.linew.spotify.organiser.feature.auth.presentation

import ru.linew.spotify.organiser.strings.UiText

data class LoginState(val exchanging: Boolean = false, val error: UiText? = null)
