package ru.linew.spotify.organiser.reviewcore.domain

interface PlaylistWriter {
    suspend fun createPrivatePlaylist(name: String): Pair<String, PlaylistInfo>
    suspend fun uploadCover(id: String, jpeg: ByteArray)
}
