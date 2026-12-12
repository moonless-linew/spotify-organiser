package ru.linew.spotify.organiser

import android.app.Application
import androidx.core.content.edit
import ru.linew.spotify.organiser.di.AppGraph
import ru.linew.spotify.organiser.history.AndroidHistory

class SpotifyOrganiserApplication : Application() {
    val graph by lazy {
        val preferences = getSharedPreferences(ONBOARDING, MODE_PRIVATE)
        val review = getSharedPreferences(REVIEW, MODE_PRIVATE)

        AppGraph(
            preferences.getBoolean(COMPLETED, false),
            AndroidSessionStorage(this),
            readReviewSettings = { review.getString(SETTINGS, null) },
            saveReviewSettings = { value -> review.edit { putString(SETTINGS, value) } },
            history = AndroidHistory.create(
                context = this,
                read = { id -> review.getString(HISTORY_PREFIX + id, null) },
                save = { id, value -> review.edit { putString(HISTORY_PREFIX + id, value) } }
            )
        ) {
            preferences.edit { putBoolean(COMPLETED, true) }
        }
    }

    private companion object {
        const val ONBOARDING = "onboarding"
        const val REVIEW = "review"
        const val COMPLETED = "completed"
        const val SETTINGS = "settings.v1"
        const val HISTORY_PREFIX = "history."
    }
}
