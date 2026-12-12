package ru.linew.spotify.organiser.reviewcore.domain

interface PlaylistWriter : ReviewWriter {
    suspend fun createPrivatePlaylist(name: String): Pair<String, PlaylistInfo>
    suspend fun renamePlaylist(id: String, name: String)
    suspend fun uploadCover(id: String, jpeg: ByteArray)
}
