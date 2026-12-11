package ru.linew.spotify.organiser.reviewcore.domain

interface LikedTracksCache {
    suspend fun load(account: String): List<Track>?
    suspend fun save(account: String, tracks: List<Track>)
}
