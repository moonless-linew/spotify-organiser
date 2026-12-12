package ru.linew.spotify.organiser.review

import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.SyncState

object ReviewUiMapper {
    private const val VISIBLE_CARDS = 3

    fun deck(review: ReviewState): DeckState {
        val start = review.history.size
        val end = minOf(start + VISIBLE_CARDS, review.tracks.size)
        val cards = if (review.track == null) emptyList() else review.tracks.subList(start, end).toList()

        return DeckState(
            cards = cards,
            history = history(review),
            library = LibraryState(
                imported = review.tracks.size,
                total = review.total,
                importing = review.nextOffset != null,
                refreshing = review.refreshOffset != null,
                error = review.loadError,
            ),
            gestures = gestures(review),
            acceptsSwipes = review.acceptsSwipes,
            canUndo = review.canResetHistory,
            writeFailed = review.sync is SyncState.Failed,
        )
    }

    private fun gestures(review: ReviewState): DeckGestures {
        val settings = review.settings
        val active = settings.activeBindings.mapValues { (_, binding) ->
            SwipeAction(binding.action, settings.label(binding.action))
        }

        return DeckGestures(active, review.draft?.associateWith(settings::label))
    }

    private fun history(review: ReviewState): HistoryState {
        val history = review.history
        val tracks = review.tracks
        val settings = review.settings
        val recent = history.indices.reversed().asSequence().flatMap { index ->
            history[index].gestures.entries.toList().asReversed().asSequence().map { (action, direction) ->
                HistoryRowState(tracks[index], settings.label(action), direction)
            }
        }

        return HistoryState(history.size, history.lastOrNull()?.exit, recent)
    }
}
