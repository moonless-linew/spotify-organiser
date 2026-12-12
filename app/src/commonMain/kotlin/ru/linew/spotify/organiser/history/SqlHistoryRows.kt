package ru.linew.spotify.organiser.history

import app.cash.sqldelight.db.SqlDriver
import ru.linew.spotify.organiser.reviewcore.data.HistoryRows

internal class SqlHistoryRows(open: () -> SqlDriver) : HistoryRows {
    private val driver = lazy(open)
    private val queries by lazy { HistoryDatabase(driver.value).historyQueries }

    override fun read(account: String): List<String>? = queries.transactionWithResult {
        if (isMigrated(account)) queries.records(account) { _, payload -> payload }.executeAsList() else null
    }

    override fun migrate(account: String, entries: Map<String, String>) {
        queries.transaction {
            if (!isMigrated(account)) {
                entries.forEach { (id, payload) -> put(account, id, payload) }
                queries.markMigrated(account)
            }
        }
    }

    private fun isMigrated(account: String) = queries.migrated(account).executeAsOne() != 0L

    override fun put(account: String, id: String, payload: String) {
        queries.putRecord(account, id, payload)
    }

    override fun remove(account: String, id: String) {
        queries.removeRecord(account, id)
    }

    override fun clear(account: String) {
        queries.clearRecords(account)
    }

    override fun close() {
        if (driver.isInitialized()) driver.value.close()
    }

    companion object {
        const val FILE_NAME = "review-history.db"
    }
}
