package ru.linew.spotify.organiser.feature.auth.data

internal class SpotifySession(val access: String, val refresh: String, val expires: Long, val scopes: String)
