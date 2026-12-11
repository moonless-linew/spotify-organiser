package ru.linew.spotify.organiser

import android.app.Application
import ru.linew.spotify.organiser.di.AppGraph
import ru.linew.spotify.organiser.di.HistoryStorage

class SpotifyOrganiserApplication : Application() {
    val graph by lazy {
        val preferences = getSharedPreferences("onboarding", MODE_PRIVATE)
        val review = getSharedPreferences("review", MODE_PRIVATE)
        AppGraph(
            preferences.getBoolean("completed", false),
            AndroidSessionStorage(this),
            readReviewSettings = { review.getString("settings.v1", null) },
            saveReviewSettings = { review.edit().putString("settings.v1", it).apply() },
            history = HistoryStorage(
                read = { id -> review.getString("history.$id", null) },
                save = { id, value -> review.edit().putString("history.$id", value).apply() }
            )
        ) {
            preferences.edit().putBoolean("completed", true).apply()
        }
    }
}
