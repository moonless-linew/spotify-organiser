package ru.linew.spotify.organiser.di

internal class PlatformSession(
    val redirectUri: String,
    val read: suspend () -> String?,
    val write: suspend (String?) -> Unit,
)
