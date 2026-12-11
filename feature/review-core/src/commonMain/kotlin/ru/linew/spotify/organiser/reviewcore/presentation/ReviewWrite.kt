package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack

internal fun ReviewState.writeFor(intent: ReviewIntent, decisions: Map<String, ReviewedCard>): ReviewedCard? {
    return when (intent) {
        RetryReviewWrite -> null
        UndoReview -> history.lastOrNull()?.let {
            val last = tracks[history.lastIndex]
            (decisions[last.id] ?: it).copy(track = last, undoing = true)
        }
        else -> reduce(intent, false).history.takeIf { it.size > history.size }?.last()
            ?.let { it.copy(track = track, pending = it.gestures.keys.any { action -> action != SkipTrack }) }
    }
}

internal val ReviewedCard.needsSync get() = pending || undoing

internal fun ReviewState.canPerform(intent: ReviewIntent): Boolean = when {
    writeFailed || undoing -> false
    nextOffset != null -> intent == RetryLibrary
    writing -> intent != RestartReview && intent != UndoReview
    else -> true
}

internal fun ReviewState.updatedDecisions(
    previous: ReviewState,
    intent: ReviewIntent,
    decisions: Map<String, ReviewedCard>,
): LinkedHashMap<String, ReviewedCard> = LinkedHashMap(decisions).apply {
    when {
        intent == RestartReview -> clear()
        history.size < previous.history.size -> remove(requireNotNull(track).id)
        else -> put(requireNotNull(previous.track).id, history.last())
    }
}
