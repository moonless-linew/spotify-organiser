package ru.linew.spotify.organiser.playlists

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.strings.UiText

data class PlaylistsState(
    val settings: ReviewSettings,
    val additions: Map<Action, Int>,
    val hasSpotifyCatalog: Boolean,
    val loading: Boolean,
    val error: UiText?,
)

fun ReviewState.playlistsState() = PlaylistsState(
    settings,
    history.flatMap { it.gestures.keys }.groupingBy { it }.eachCount(),
    hasSpotifyCatalog,
    playlistsLoading,
    playlistsError
)
