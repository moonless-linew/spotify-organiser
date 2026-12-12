package ru.linew.spotify.organiser.review.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.UiText

data class ReviewUiState(
    val deck: DeckState = DeckState(),
    val playback: PlaybackState = PlaybackState(),
) {
    internal companion object {
        const val COUNT_SEPARATOR = " / "
        const val ACTION_SEPARATOR = " · "
    }
}

data class DeckState(
    val cards: List<Track> = emptyList(),
    val history: HistoryState = HistoryState(),
    val library: LibraryState = LibraryState(),
    val gestures: DeckGestures = DeckGestures(),
    val acceptsSwipes: Boolean = false,
    val canUndo: Boolean = false,
    val writeFailed: Boolean = false,
) {
    val track get() = cards.firstOrNull()
    val draft get() = gestures.draft

    internal companion object {
        const val ASSET_PREFIX = "files/"
        const val COVER_TAG_PREFIX = "album-cover-"
        const val DETAIL_SEPARATOR = " · "
    }
}

data class LibraryState(
    val imported: Int = 0,
    val total: Int = 0,
    val importing: Boolean = false,
    val refreshing: Boolean = false,
    val error: UiText? = null,
) {
    internal companion object {
        const val PROGRESS_LABEL = "Review progress"
    }
}

data class HistoryState(
    val count: Int = 0,
    val lastExit: SwipeVector? = null,
    val recent: Sequence<HistoryRowState> = emptySequence(),
) {
    internal companion object {
        const val LABEL_SEPARATOR = " · "
    }
}

data class HistoryRowState(val track: Track, val label: UiText, val direction: Direction?)

data class DeckGestures(
    val active: Map<Direction, SwipeAction> = emptyMap(),
    val draft: Map<Action, UiText>? = null,
) {
    fun nearest(x: Float, y: Float) = Direction.nearest(x, y, active.keys)
}

data class SwipeAction(val action: Action, val label: UiText)
