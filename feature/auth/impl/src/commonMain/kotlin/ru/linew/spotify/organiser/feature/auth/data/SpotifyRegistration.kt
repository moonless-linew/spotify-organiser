package ru.linew.spotify.organiser.feature.auth.data

import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore

internal class SpotifyRegistration(val clientId: String, val redirectUri: String = SpotifyAuthStore.REDIRECT_URI)
