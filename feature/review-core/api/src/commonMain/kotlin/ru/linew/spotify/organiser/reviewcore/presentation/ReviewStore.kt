package ru.linew.spotify.organiser.reviewcore.presentation

import kotlinx.coroutines.flow.StateFlow
import ru.linew.spotify.organiser.reviewcore.domain.Action

const val MAX_PLAYLIST_NAME_LENGTH = 60

interface ReviewStore {
    val state: StateFlow<ReviewState>

    suspend fun dispatch(intent: ReviewIntent)

    suspend fun loadPage(offset: Int)
    suspend fun loadPlaylists(refresh: Boolean = false)
    suspend fun createPlaylist(name: String): Action
    suspend fun editPlaylist(action: Action, name: String, jpeg: ByteArray?)

    fun clearSession()
}
