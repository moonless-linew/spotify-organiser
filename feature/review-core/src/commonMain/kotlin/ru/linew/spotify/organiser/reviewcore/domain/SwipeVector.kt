package ru.linew.spotify.organiser.reviewcore.domain

import kotlin.math.PI

data class SwipeVector(val x: Float, val y: Float) {
    companion object {
        val up = SwipeVector(0f, -1f)

        fun forDirection(direction: Direction): SwipeVector {
            val angle = direction.ordinal * 2 * PI / Direction.entries.size
            return SwipeVector(kotlin.math.sin(angle).toFloat(), -kotlin.math.cos(angle).toFloat())
        }
    }
}
