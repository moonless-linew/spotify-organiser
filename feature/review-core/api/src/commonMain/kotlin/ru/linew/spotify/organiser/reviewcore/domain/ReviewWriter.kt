package ru.linew.spotify.organiser.reviewcore.domain

interface ReviewWriter {
    suspend fun setLiked(trackId: String, liked: Boolean)
    suspend fun playlistOccurrences(id: String, trackId: String): Int
    suspend fun setPlaylistTrack(id: String, trackId: String, add: Boolean)
}
