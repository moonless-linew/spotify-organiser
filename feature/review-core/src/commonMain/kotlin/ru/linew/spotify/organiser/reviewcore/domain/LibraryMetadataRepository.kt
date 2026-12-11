package ru.linew.spotify.organiser.reviewcore.domain

interface LibraryMetadataRepository {
    suspend fun accountId(): String
    suspend fun playlists(): Map<String, PlaylistInfo>
}
