package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.east
import ru.linew.spotify.organiser.strings.north
import ru.linew.spotify.organiser.strings.northeast
import ru.linew.spotify.organiser.strings.northwest
import ru.linew.spotify.organiser.strings.south
import ru.linew.spotify.organiser.strings.southeast
import ru.linew.spotify.organiser.strings.southwest
import ru.linew.spotify.organiser.strings.west
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

enum class Direction(val title: org.jetbrains.compose.resources.StringResource) {
    North(Res.string.north), NorthEast(Res.string.northeast), East(Res.string.east),
    SouthEast(Res.string.southeast), South(Res.string.south), SouthWest(Res.string.southwest),
    West(Res.string.west), NorthWest(Res.string.northwest);

    companion object {
        private const val ANGLE_TOLERANCE = 1e-7

        fun nearest(dx: Float, dy: Float, active: Set<Direction>): Direction? {
            if (dx == 0f && dy == 0f) return null

            val sides = entries.size
            val angle = (atan2(dx.toDouble(), -dy.toDouble()) * sides / (2 * PI) + sides) % sides
            var best: Direction? = null
            var distance = Double.POSITIVE_INFINITY
            var clockwise = Double.POSITIVE_INFINITY

            for (direction in active) {
                val turn = (direction.ordinal - angle + sides) % sides
                val delta = minOf(turn, sides - turn)
                val tied = abs(delta - distance) <= ANGLE_TOLERANCE
                if (delta < distance - ANGLE_TOLERANCE || (tied && turn < clockwise)) {
                    best = direction
                    distance = delta
                    clockwise = turn
                }
            }

            return best
        }
    }
}
