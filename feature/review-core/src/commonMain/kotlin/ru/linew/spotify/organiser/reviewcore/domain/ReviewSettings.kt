package ru.linew.spotify.organiser.reviewcore.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

private const val ANGLE_TOLERANCE = 1e-7

data class ReviewSettings(
    val playlists: List<String>,
    val bindings: Map<Direction, Binding>,
    val spotifyPlaylists: Map<String, PlaylistInfo> = emptyMap(),
    val useSpotifyCatalog: Boolean = false,
    val coverPreviews: Map<Action, ByteArray> = emptyMap(),
    val localPlaylistNames: Map<String, String> = emptyMap()
) {
    val playlistActions get() = if (useSpotifyCatalog) {
        spotifyPlaylists.keys.map(
            ::SpotifyPlaylist
        )
    } else {
        playlists.map(::LocalPlaylist)
    }
    fun available(action: Action) = when (action) {
        is SpotifyPlaylist -> action.id in spotifyPlaylists
        is LocalPlaylist -> !useSpotifyCatalog && action.name in playlists
        else -> true
    }
    fun nearest(dx: Float, dy: Float): Direction? {
        if (dx == 0f && dy == 0f) return null
        val sides = Direction.entries.size
        val angle = (atan2(dx.toDouble(), -dy.toDouble()) * sides / (2 * PI) + sides) % sides
        var best: Direction? = null
        var distance = Double.POSITIVE_INFINITY
        var clockwise = Double.POSITIVE_INFINITY
        for ((direction, binding) in bindings) {
            if (!binding.enabled || !available(binding.action)) continue
            val turn = (direction.ordinal - angle + sides) % sides
            val delta = minOf(turn, sides - turn)
            if (delta < distance - ANGLE_TOLERANCE || (abs(delta - distance) <= ANGLE_TOLERANCE && turn < clockwise)) {
                best = direction
                distance = delta
                clockwise = turn
            }
        }
        return best
    }

    companion object {
        fun initial(): ReviewSettings {
            val jazz = "Ночной джаз"
            val driving = "В дороге"
            val repeat = "На повторе"
            val evening = "Тихий вечер"
            val focus = "Фокус"
            val morning = "Утро"
            val actions = listOf(
                SkipTrack,
                LocalPlaylist(repeat),
                LocalPlaylist(driving),
                LocalPlaylist(evening),
                RemoveLike,
                LocalPlaylist(focus),
                LocalPlaylist(jazz),
                LocalPlaylist(morning)
            )
            return ReviewSettings(
                listOf(jazz, driving, repeat, evening, focus, morning),
                Direction.entries.associateWith {
                    Binding(
                        actions[it.ordinal],
                        it in setOf(Direction.North, Direction.East, Direction.South, Direction.West)
                    )
                }
            )
        }
    }
}
