package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist

data class PlaylistOption(val action: Action, val name: String, val artwork: Any?) {
    companion object {
        fun from(settings: ReviewSettings): List<PlaylistOption> = settings.playlistActions.map { action ->
            val url = (action as? SpotifyPlaylist)?.let { settings.spotifyPlaylists[it.id]?.coverUrl }
            PlaylistOption(action, settings.playlistName(action).orEmpty(), settings.coverPreviews[action] ?: url)
        }
    }
}
