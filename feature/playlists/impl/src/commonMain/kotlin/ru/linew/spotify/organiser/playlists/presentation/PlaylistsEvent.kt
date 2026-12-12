package ru.linew.spotify.organiser.playlists.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action

internal sealed interface PlaylistsEvent {
    data class Edit(val action: Action?) : PlaylistsEvent
    data class Change(val editor: PlaylistEditor?) : PlaylistsEvent
    data object Save : PlaylistsEvent
    data object Refresh : PlaylistsEvent
}
