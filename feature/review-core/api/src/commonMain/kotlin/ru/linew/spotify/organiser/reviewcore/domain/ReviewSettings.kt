package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.LiteralText
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.UiText
import ru.linew.spotify.organiser.strings.playlist_unavailable
import ru.linew.spotify.organiser.strings.skip
import ru.linew.spotify.organiser.strings.unlike

data class ReviewSettings(
    val playlists: List<String>,
    val bindings: Map<Direction, Binding>,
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

    val activeBindings get() = bindings.filterValues { it.enabled && available(it.action) }

    fun nearest(dx: Float, dy: Float) = Direction.nearest(dx, dy, activeBindings.keys)

    fun playlistName(action: Action?): String? = when (action) {
        is LocalPlaylist -> localPlaylistNames[action.name] ?: action.name
        is SpotifyPlaylist -> spotifyPlaylists[action.id]?.name
        else -> null
    }

    fun label(action: Action): UiText =
        when (action) {
            SkipTrack -> ResourceText(Res.string.skip)
            RemoveLike -> ResourceText(Res.string.unlike)
            is LocalPlaylist, is SpotifyPlaylist ->
                playlistName(action)?.let(::LiteralText)
                    ?: ResourceText(Res.string.playlist_unavailable)
        }

    companion object {
        fun initial() = ReviewSettings(
            playlists = emptyList(),
            bindings = Direction.entries.associateWith { direction ->
                when (direction) {
                    Direction.North -> Binding(SkipTrack)
                    Direction.South -> Binding(RemoveLike)
                    Direction.East, Direction.West -> Binding(SkipTrack, enabled = false, autoPlaylist = true)
                    else -> Binding(SkipTrack, enabled = false)
                }
            },
        )
    }
}
