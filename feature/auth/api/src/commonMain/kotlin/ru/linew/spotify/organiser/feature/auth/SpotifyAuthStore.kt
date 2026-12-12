package ru.linew.spotify.organiser.feature.auth

import kotlinx.coroutines.flow.StateFlow

interface SpotifyAuthStore {
    val state: StateFlow<AuthState>
    val permitsPlayback: Boolean

    fun begin(): String?
    fun browserClosed()
    fun complete(callback: String)

    suspend fun signOut(): Boolean
    suspend fun tokenForRequest(rejected: String?): String

    companion object {
        const val REDIRECT_URI = "ru.linew.spotify.organiser.auth://spotify/callback"
    }
}
