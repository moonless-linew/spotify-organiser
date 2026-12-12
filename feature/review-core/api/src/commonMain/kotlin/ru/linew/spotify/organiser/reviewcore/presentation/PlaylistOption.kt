package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist

data class PlaylistOption(val action: Action, val name: String, val artwork: Any?) {
    companion object {
        fun from(settings: ReviewSettings): List<PlaylistOption> = settings.catalog.playlistActions.map { action ->
            val url = (action as? SpotifyPlaylist)?.let { settings.catalog.spotifyPlaylists[it.id]?.coverUrl }
            PlaylistOption(
                action,
                settings.catalog.playlistName(action).orEmpty(),
                settings.catalog.coverPreviews[action] ?: url
            )
        }
    }
}
