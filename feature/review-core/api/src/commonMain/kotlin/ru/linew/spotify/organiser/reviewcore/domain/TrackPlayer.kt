package ru.linew.spotify.organiser.reviewcore.domain

interface TrackPlayer {
    suspend fun status(): PlaybackStatus
    suspend fun setPlaying(track: Track, playing: Boolean): PlaybackResult
}
