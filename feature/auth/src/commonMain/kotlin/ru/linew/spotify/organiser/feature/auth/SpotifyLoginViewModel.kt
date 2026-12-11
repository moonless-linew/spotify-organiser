package ru.linew.spotify.organiser.feature.auth

import androidx.lifecycle.ViewModel

class SpotifyLoginViewModel(private val auth: SpotifyAuthStore) : ViewModel() {
    val state = auth.state
    suspend fun signOut() = auth.signOut()
    fun beginLogin() = auth.begin()
}
