package ru.linew.spotify.organiser.playlists

import androidx.compose.runtime.Composable
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

interface PlaylistsEntry {
    @Composable
    fun Content(store: ReviewStore)
}
