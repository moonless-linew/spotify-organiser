package ru.linew.spotify.organiser.reviewcore.domain

data class Binding(val action: Action, val enabled: Boolean = true, val autoPlaylist: Boolean = false)
