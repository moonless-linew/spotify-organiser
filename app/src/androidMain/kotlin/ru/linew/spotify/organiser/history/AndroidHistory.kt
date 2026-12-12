package ru.linew.spotify.organiser.history

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import ru.linew.spotify.organiser.di.HistoryStorage

object AndroidHistory {
    fun create(
        context: Context,
        read: (String) -> String?,
        save: (String, String) -> Unit,
    ) = HistoryStorage(
        read,
        save,
        SqlHistoryRows {
            AndroidSqliteDriver(HistoryDatabase.Schema, context.applicationContext, SqlHistoryRows.FILE_NAME)
        }
    )
}
