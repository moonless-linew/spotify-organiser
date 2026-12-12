package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.LiteralText
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.UiText
import ru.linew.spotify.organiser.strings.playlist_unavailable
import ru.linew.spotify.organiser.strings.skip
import ru.linew.spotify.organiser.strings.unlike

data class ReviewSettings(
    val bindings: Map<Direction, Binding>,
    val catalog: PlaylistCatalog = PlaylistCatalog(),
) {
    val activeBindings get() = bindings.filterValues { it.enabled && catalog.available(it.action) }

    fun nearest(dx: Float, dy: Float) = Direction.nearest(dx, dy, activeBindings.keys)

    fun label(action: Action): UiText =
        when (action) {
            SkipTrack -> ResourceText(Res.string.skip)
            RemoveLike -> ResourceText(Res.string.unlike)
            is LocalPlaylist, is SpotifyPlaylist ->
                catalog.playlistName(action)?.let(::LiteralText)
                    ?: ResourceText(Res.string.playlist_unavailable)
        }

    companion object {
        fun initial() = ReviewSettings(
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
