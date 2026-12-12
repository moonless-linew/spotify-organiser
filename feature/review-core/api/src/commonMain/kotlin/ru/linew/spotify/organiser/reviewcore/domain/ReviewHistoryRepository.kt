package ru.linew.spotify.organiser.reviewcore.domain

interface ReviewHistoryRepository {
    fun load(account: String): Map<String, ReviewedCard>
    fun save(account: String, decisions: Map<String, ReviewedCard>)
}
