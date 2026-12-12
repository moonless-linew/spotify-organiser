package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.ReviewHistoryRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard

internal class ReviewHistory(private val repository: ReviewHistoryRepository?) {
    var account: String? = null
        private set

    val decisions = linkedMapOf<String, ReviewedCard>()

    fun restore(id: String) {
        val saved = repository?.load(id).orEmpty()

        account = id
        decisions.clear()
        decisions.putAll(saved)
    }

    fun save(entries: Map<String, ReviewedCard> = decisions) {
        account?.let { repository?.save(it, entries) }
    }

    fun applyLocal(previous: ReviewState, next: ReviewState, intent: ReviewIntent) {
        if (previous.history.size == next.history.size && intent != RestartReview) return

        val updated = LinkedHashMap(decisions)
        when {
            intent == RestartReview -> updated.clear()
            next.history.size < previous.history.size -> updated.remove(requireNotNull(next.track).id)
            else -> updated[requireNotNull(previous.track).id] = next.history.last()
        }

        save(updated)

        decisions.clear()
        decisions.putAll(updated)
    }

    fun clear() {
        account = null
        decisions.clear()
    }
}
