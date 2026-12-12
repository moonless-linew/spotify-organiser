package ru.linew.spotify.organiser.reviewcore.domain

interface ReviewHistoryRepository {
    fun load(account: String): Map<String, ReviewedCard>
    fun put(account: String, id: String, card: ReviewedCard)
    fun remove(account: String, id: String)
    fun clear(account: String)
    fun close() {}
}
