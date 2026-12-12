package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.ReviewHistoryRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard

internal class ReviewHistory(private val repository: ReviewHistoryRepository?) {
    var account: String? = null
        private set

    private val records = linkedMapOf<String, ReviewedCard>()
    private val dirty = linkedSetOf<String>()
    val decisions: Map<String, ReviewedCard> get() = records

    fun restore(id: String, saved: Map<String, ReviewedCard>) {
        clear()
        account = id
        records.putAll(saved)
    }

    fun stage(id: String, card: ReviewedCard?) {
        if (card == null) records.remove(id) else records[id] = card
        dirty += id
    }

    fun flush() {
        val changes = dirty.iterator()
        while (changes.hasNext()) {
            val id = changes.next()
            persist(id, records[id])
            changes.remove()
        }
    }

    private fun persist(id: String, card: ReviewedCard?) {
        val owner = account ?: return
        if (card == null) repository?.remove(owner, id) else repository?.put(owner, id, card)
    }

    fun applyLocal(previous: ReviewState, next: ReviewState, intent: ReviewIntent) {
        when {
            intent == RestartReview -> {
                account?.let { repository?.clear(it) }
                records.clear()
                dirty.clear()
            }
            next.deck.history.size < previous.deck.history.size -> {
                val id = requireNotNull(next.track).id
                persist(id, null)
                records.remove(id)
            }
            next.deck.history.size > previous.deck.history.size -> {
                val id = requireNotNull(previous.track).id
                val card = next.deck.history.last()
                persist(id, card)
                records[id] = card
            }
        }
    }

    fun clear() {
        account = null
        records.clear()
        dirty.clear()
    }
}
