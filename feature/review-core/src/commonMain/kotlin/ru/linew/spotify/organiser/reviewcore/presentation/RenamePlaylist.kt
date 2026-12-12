package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.playlistName

internal fun ReviewSettings.renamePlaylist(action: Action, title: String): ReviewSettings = when (action) {
    is SpotifyPlaylist -> {
        val renamed = spotifyPlaylists.getValue(action.id).copy(name = title)
        copy(spotifyPlaylists = spotifyPlaylists + (action.id to renamed))
    }
    is LocalPlaylist -> {
        require(playlistActions.none { it != action && playlistName(it).equals(title, ignoreCase = true) })
        copy(localPlaylistNames = localPlaylistNames + (action.name to title))
    }
    else -> error("Expected a playlist")
}
