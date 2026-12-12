package ru.linew.spotify.organiser.reviewcore.presentation

import kotlinx.coroutines.flow.StateFlow
import ru.linew.spotify.organiser.reviewcore.domain.Action

const val MAX_PLAYLIST_NAME_LENGTH = 60

interface ReviewReader {
    val state: StateFlow<ReviewState>
}

interface ReviewStore : ReviewReader {
    suspend fun dispatch(intent: ReviewIntent)
}

interface PlaylistLoader {
    suspend fun loadPlaylists(refresh: Boolean = false)
}

interface LibraryStore : ReviewStore, PlaylistLoader {
    suspend fun loadPage(offset: Int)
}

interface PlaylistStore : ReviewReader, PlaylistLoader {
    suspend fun createPlaylist(name: String): Action
    suspend fun editPlaylist(action: Action, name: String, jpeg: ByteArray?)
}

interface GestureStore : ReviewReader {
    suspend fun updateGesture(intent: GestureIntent)
}

interface AssignmentStore : GestureStore, PlaylistLoader

interface ReviewSessionStore : LibraryStore, PlaylistStore, AssignmentStore {
    fun clearSession()
}
