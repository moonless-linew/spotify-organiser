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
    val undoing: Boolean = false,
    val writeFailed: Boolean = false,
    val loadError: UiText? = null,
    val refreshOffset: Int? = null
) {
    val canResetHistory get() = history.isNotEmpty() && nextOffset == null && !writing && !undoing && !writeFailed
    val draft get() = selectedGestures?.keys
    val track get() = if (nextOffset == null) tracks.getOrNull(history.size) else null
    val requestedOffset get() = (nextOffset ?: refreshOffset)?.takeIf { loadError == null }
}
