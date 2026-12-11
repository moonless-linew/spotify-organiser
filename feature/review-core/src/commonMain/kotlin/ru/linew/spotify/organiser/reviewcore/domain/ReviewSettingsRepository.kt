package ru.linew.spotify.organiser.reviewcore.domain

interface ReviewSettingsRepository {
    fun load(): ReviewSettings
    fun save(settings: ReviewSettings)
}
