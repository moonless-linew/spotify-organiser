package ru.linew.spotify.organiser.ui.icons

object GestureSymbols {
    private const val DIRECTION_ARROWS = "↑↗→↘↓↙←↖"

    fun symbol(clockwiseIndex: Int): String = DIRECTION_ARROWS[clockwiseIndex].toString()
}
