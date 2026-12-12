package ru.linew.spotify.organiser.reviewcore.domain

data class PlaylistCatalog(
    val playlists: List<String> = emptyList(),
    val spotifyPlaylists: Map<String, PlaylistInfo> = emptyMap(),
    val useSpotifyCatalog: Boolean = false,
    val coverPreviews: Map<Action, ByteArray> = emptyMap(),
    val localPlaylistNames: Map<String, String> = emptyMap()
) {
    val playlistActions get() = if (useSpotifyCatalog) {
        spotifyPlaylists.keys.map(::SpotifyPlaylist)
    } else {
        playlists.map(::LocalPlaylist)
    }

    fun available(action: Action) = when (action) {
        is SpotifyPlaylist -> action.id in spotifyPlaylists
        is LocalPlaylist -> !useSpotifyCatalog && action.name in playlists
        else -> true
    }

    fun playlistName(action: Action?): String? = when (action) {
        is LocalPlaylist -> localPlaylistNames[action.name] ?: action.name
        is SpotifyPlaylist -> spotifyPlaylists[action.id]?.name
        else -> null
    }
}
