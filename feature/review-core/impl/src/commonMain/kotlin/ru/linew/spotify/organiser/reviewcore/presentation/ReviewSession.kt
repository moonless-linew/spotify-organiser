package ru.linew.spotify.organiser.reviewcore.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import ru.linew.spotify.organiser.reviewcore.domain.ReviewHistoryRepository

internal class ReviewSession(initial: ReviewState, repository: ReviewHistoryRepository?) {
    val current = MutableStateFlow(initial)
    val history = ReviewHistory(repository)
    var generation = 0L
        private set

    fun reset(state: ReviewState) {
        generation++
        history.clear()
        current.value = state
    }
}
