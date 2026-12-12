package ru.linew.spotify.organiser.di

import ru.linew.spotify.organiser.reviewcore.data.LocalLikedTracks
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksCache
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage

class HistoryStorage(val read: (String) -> String?, val save: (String, String) -> Unit) {
    internal fun reviewStorage(cache: LikedTracksCache = LocalLikedTracks(read, save)) =
        ReviewStorage(LocalReviewHistory(read, save), cache)

    internal companion object {
        const val COMPLETED = "true"
        const val ONBOARDED = "onboarded"
        const val SETTINGS = "settings"
        const val HISTORY_PREFIX = "history/"
    }
}
