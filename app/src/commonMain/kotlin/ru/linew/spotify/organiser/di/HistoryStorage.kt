package ru.linew.spotify.organiser.di

import ru.linew.spotify.organiser.reviewcore.data.HistoryRows
import ru.linew.spotify.organiser.reviewcore.data.LocalLikedTracks
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksCache
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage

class HistoryStorage internal constructor(
    private val read: (String) -> String?,
    private val save: (String, String) -> Unit,
    private val rows: HistoryRows? = null,
) {
    internal fun reviewStorage(cache: LikedTracksCache = LocalLikedTracks(read, save)) =
        ReviewStorage(rows?.let { LocalReviewHistory(it, read) } ?: LocalReviewHistory(read, save), cache)

    internal companion object {
        const val COMPLETED = "true"
        const val ONBOARDED = "onboarded"
        const val SETTINGS = "settings"
        const val HISTORY_PREFIX = "history/"
    }
}
