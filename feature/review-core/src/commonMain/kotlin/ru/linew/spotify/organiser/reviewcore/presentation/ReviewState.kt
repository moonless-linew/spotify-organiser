package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.UiText

data class ReviewState(
    val settings: ReviewSettings = ReviewSettings.initial(),
    val history: List<ReviewedCard> = emptyList(),
    val selectedGestures: Map<Action, Direction>? = null,
    val tracks: List<Track> = emptyList(),
    val total: Int = tracks.size,
    val nextOffset: Int? = null,
    val hasSpotifyCatalog: Boolean = false,
    val playlistsLoading: Boolean = false,
    val playlistsError: UiText? = null,
    val writing: Boolean = false,
    val writeFailed: Boolean = false,
    val loadError: UiText? = null
) {
    val draft get() = selectedGestures?.keys
    val track get() = tracks.getOrNull(history.size)
    val requestedOffset get() = nextOffset?.takeIf {
        loadError == null && tracks.size - history.size <= PREFETCH_REMAINING
    }
}

private const val PREFETCH_REMAINING = 3
