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

enum class Direction(val title: org.jetbrains.compose.resources.StringResource) {
    North(Res.string.north), NorthEast(Res.string.northeast), East(Res.string.east),
    SouthEast(Res.string.southeast), South(Res.string.south), SouthWest(Res.string.southwest),
    West(Res.string.west), NorthWest(Res.string.northwest)
}
