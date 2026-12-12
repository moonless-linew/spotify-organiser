package ru.linew.spotify.organiser.assignment.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.PlaylistOption
import ru.linew.spotify.organiser.strings.UiText

data class AssignmentState(
    val direction: Direction,
    val selected: Action,
    val playlistLabel: UiText? = null,
    val playlists: List<PlaylistOption> = emptyList(),
    val loading: Boolean = false,
    val error: UiText? = null,
) {
    internal companion object {
        const val CHOOSE_PLAYLIST_TAG = "choose-playlist"
        const val EMPTY_QUERY = ""
    }
}
