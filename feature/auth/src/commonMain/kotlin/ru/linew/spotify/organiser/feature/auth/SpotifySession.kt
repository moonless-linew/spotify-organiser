package ru.linew.spotify.organiser.feature.auth

internal class SpotifySession(val access: String, val refresh: String, val expires: Long, val scopes: String)
