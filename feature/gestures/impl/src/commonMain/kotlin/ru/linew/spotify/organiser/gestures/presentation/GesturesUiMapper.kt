package ru.linew.spotify.organiser.gestures.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings

object GesturesUiMapper {
    fun from(settings: ReviewSettings) = GesturesState(
        Direction.entries.map { direction ->
            val binding = settings.bindings.getValue(direction)
            GestureRow(direction, settings.label(binding.action), binding.enabled)
        }
    )
}
