package ru.linew.spotify.organiser.playlists

import ru.linew.spotify.organiser.reviewcore.presentation.PlaylistOption
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState

object PlaylistsUiMapper {
    fun from(review: ReviewState): PlaylistsState {
        val additions = review.history.asSequence().flatMap { it.gestures.keys }.groupingBy { it }.eachCount()
        val gestures = review.settings.bindings.entries.filter { it.value.enabled }
            .groupBy({ it.value.action }, { it.key })
        val rows = PlaylistOption.from(review.settings).map { playlist ->
            PlaylistRowState(playlist, gestures[playlist.action].orEmpty(), additions[playlist.action] ?: 0)
        }

        return PlaylistsState(rows, review.hasSpotifyCatalog, review.playlistsLoading, review.playlistsError)
    }
}
