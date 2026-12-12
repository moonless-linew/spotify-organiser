package ru.linew.spotify.organiser.review.presentation

import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.SyncState

object ReviewUiMapper {
    private const val VISIBLE_CARDS = 3

    fun deck(review: ReviewState): DeckState {
        val start = review.deck.history.size
        val end = minOf(start + VISIBLE_CARDS, review.deck.tracks.size)
        val cards = if (review.track == null) emptyList() else review.deck.tracks.subList(start, end).toList()

        return DeckState(
            cards = cards,
            history = history(review),
            library = LibraryState(
                imported = review.deck.tracks.size,
                total = review.deck.total,
                importing = review.library.nextOffset != null,
                refreshing = review.library.refreshOffset != null,
                error = review.library.error,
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

        return DeckGestures(active, review.gestures.draft?.associateWith(settings::label))
    }

    private fun history(review: ReviewState): HistoryState {
        val history = review.deck.history
        val tracks = review.deck.tracks
        val settings = review.settings
        val recent = history.indices.reversed().asSequence().flatMap { index ->
            history[index].gestures.entries.toList().asReversed().asSequence().map { (action, direction) ->
                HistoryRowState(tracks[index], settings.label(action), direction)
            }
        }

        return HistoryState(history.size, history.lastOrNull()?.exit, recent)
    }
}
