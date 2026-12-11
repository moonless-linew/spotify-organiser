package ru.linew.spotify.organiser.network

data class SavedTrack(
    val id: String,
    val title: String,
    val artists: List<String>,
    val durationMs: Long,
    val coverUrl: String?,
    val addedAt: String? = null,
)
