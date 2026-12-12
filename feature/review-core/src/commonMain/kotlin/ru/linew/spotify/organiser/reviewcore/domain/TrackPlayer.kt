package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.UiText

interface TrackPlayer {
    suspend fun status(): PlaybackStatus
    suspend fun setPlaying(track: Track, playing: Boolean): UiText?
}
