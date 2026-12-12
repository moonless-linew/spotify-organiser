package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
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
    val sync: SyncState = SyncState.Idle,
    val loadError: UiText? = null,
    val refreshOffset: Int? = null
) {
    val canResetHistory get() = history.isNotEmpty() && nextOffset == null && sync == SyncState.Idle
    val acceptsSwipes get() =
        sync == SyncState.Idle || (sync is SyncState.Writing && sync.operation == SyncOperation.Save)

    val draft get() = selectedGestures?.keys
    val track get() = if (nextOffset == null) tracks.getOrNull(history.size) else null
    val requestedOffset get() = (nextOffset ?: refreshOffset)?.takeIf { loadError == null }
}

sealed interface SyncState {
    data object Idle : SyncState
    data class Writing(val operation: SyncOperation) : SyncState
    data class Failed(val operation: SyncOperation) : SyncState

    // A later swipe failed to persist while an earlier Spotify request was still running.
    data object FinishingAfterFailure : SyncState
}
