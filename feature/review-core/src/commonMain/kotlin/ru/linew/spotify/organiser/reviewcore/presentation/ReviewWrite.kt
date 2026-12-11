package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard

internal fun ReviewState.writeFor(intent: ReviewIntent, decisions: Map<String, ReviewedCard>): ReviewedCard? {
    return when (intent) {
        RetryReviewWrite -> decisions.values.singleOrNull { it.pending || it.undoing }
        UndoReview -> history.lastOrNull()?.let {
            it.copy(track = tracks[history.lastIndex], undoing = true)
        }
        else -> reduce(intent, false).history.takeIf { it.size > history.size }?.last()
            ?.copy(track = track, pending = true)
    }
}
