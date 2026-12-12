package ru.linew.spotify.organiser.history

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import ru.linew.spotify.organiser.di.HistoryStorage

object IosHistory {
    fun create(
        read: (String) -> String?,
        save: (String, String) -> Unit,
    ) = HistoryStorage(
        read,
        save,
        SqlHistoryRows {
            NativeSqliteDriver(HistoryDatabase.Schema, SqlHistoryRows.FILE_NAME)
        }
    )
}
