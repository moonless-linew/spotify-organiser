package ru.linew.spotify.organiser.network

class SpotifyAccessToken(val value: String, val lifetimeSeconds: Long, val refreshToken: String?, val scope: String?)
