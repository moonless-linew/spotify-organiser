package ru.linew.spotify.organiser.assignment.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.presentation.PlaylistOption
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState

object AssignmentUiMapper {
    fun from(review: ReviewState, direction: Direction): AssignmentState {
        val settings = review.settings
        val action = settings.bindings.getValue(direction).action
        val playlist = action is LocalPlaylist || action is SpotifyPlaylist

        return AssignmentState(
            direction,
            action,
            playlistLabel = if (playlist) settings.label(action) else null,
            playlists = PlaylistOption.from(settings),
            loading = review.playlists.loading,
            error = review.playlists.error,
        )
    }
}
