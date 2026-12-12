package ru.linew.spotify.organiser.playlists.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.presentation.PlaylistOption
import ru.linew.spotify.organiser.strings.UiText

data class PlaylistsState(
    val rows: List<PlaylistRowState> = emptyList(),
    val hasSpotifyCatalog: Boolean = false,
    val loading: Boolean = false,
    val error: UiText? = null,
    val editor: PlaylistEditor? = null,
) {
    fun row(action: Action?) = rows.firstOrNull { it.playlist.action == action }

    fun hasDuplicateName(editor: PlaylistEditor) = !hasSpotifyCatalog && rows.any { (playlist) ->
        playlist.action != editor.target && playlist.name.equals(editor.name.trim(), ignoreCase = true)
    }

    internal companion object {
        const val GESTURE_SEPARATOR = " "
    }
}

data class PlaylistRowState(val playlist: PlaylistOption, val gestures: List<Direction>, val additions: Int)
