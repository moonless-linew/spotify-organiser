package ru.linew.spotify.organiser.reviewcore.domain

fun interface LikedTracksRepository {
    suspend fun load(offset: Int): TrackPage
}
