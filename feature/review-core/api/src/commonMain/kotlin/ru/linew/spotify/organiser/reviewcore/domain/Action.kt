package ru.linew.spotify.organiser.reviewcore.domain

sealed interface Action

data object SkipTrack : Action

data object RemoveLike : Action

data class LocalPlaylist(val name: String) : Action

data class SpotifyPlaylist(val id: String) : Action
