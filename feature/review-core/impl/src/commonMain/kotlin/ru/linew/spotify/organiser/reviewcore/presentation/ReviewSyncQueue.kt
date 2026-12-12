package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.reviewcore.domain.ReviewWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation

internal class ReviewSyncQueue(private val session: ReviewSession, writer: ReviewWriter) {
    private val sync = SyncReview(writer)
    private val current = session.current
    private val history = session.history

    suspend fun enqueue(next: ReviewState, change: ReviewedCard) {
        val id = requireNotNull(change.track).id
        val cards = if (change.undoing) next.deck.history else next.deck.history.dropLast(1) + change
        val updated = next.copy(deck = next.deck.copy(history = cards))
        history.stage(id, change)

        runCatchingCancellable { history.flush() }.onFailure {
            val failure = when (next.sync) {
                is SyncState.Writing -> SyncState.FinishingAfterFailure
                else -> SyncState.Failed(change.pendingOperation ?: SyncOperation.Save)
            }
            current.value = updated.copy(sync = failure)
            return
        }

        val operation = change.pendingOperation
        if (next.sync == SyncState.Idle && operation != null) {
            drain(updated, operation)
        } else {
            current.value = updated
        }
    }

    suspend fun retry() {
        val state = current.value
        val failure = state.sync as? SyncState.Failed ?: return

        drain(state, failure.operation)
    }

    private suspend fun drain(state: ReviewState, operation: SyncOperation) {
        val generation = session.generation
        fun checkpoint() = check(generation == session.generation)

        current.value = state.copy(sync = SyncState.Writing(operation))
        var result: SyncState = SyncState.Failed(operation)

        try {
            runCatchingCancellable {
                sync.drainQueue(history, ::checkpoint)
                checkpoint()
            }.onSuccess {
                if (current.value.sync != SyncState.FinishingAfterFailure) result = SyncState.Idle
            }
        } finally {
            if (generation == session.generation) current.value = current.value.copy(sync = result)
        }
    }

    fun writeFor(
        previous: ReviewState,
        intent: ReviewIntent,
        next: ReviewState,
    ): ReviewedCard? = when {
        intent == UndoReview && previous.deck.history.isNotEmpty() -> {
            val last = previous.deck.tracks[previous.deck.history.lastIndex]
            val decision = history.decisions[last.id] ?: previous.deck.history.last()
            decision.copy(track = last, pendingOperation = SyncOperation.Undo)
        }
        next.deck.history.size > previous.deck.history.size -> {
            val card = next.deck.history.last()
            val operation = SyncOperation.Save.takeIf { card.gestures.keys.any { it != SkipTrack } }
            card.copy(track = previous.track, pendingOperation = operation)
        }
        else -> null
    }
}
