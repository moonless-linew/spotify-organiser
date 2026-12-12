package ru.linew.spotify.organiser.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlHistoryRowsTest {
    @Test
    fun migrationSurvivesReopeningWithoutReplayingOldDecisions() {
        val path = Files.createTempFile(PREFIX, SUFFIX)
        fun open() = SqlHistoryRows { JdbcSqliteDriver(JDBC + path, schema = HistoryDatabase.Schema) }

        try {
            val history = LocalReviewHistory(open()) { LEGACY }
            try {
                val saved = history.load(OWNER)
                val pending = saved.getValue(FIRST)
                assertEquals(SyncOperation.Save, pending.pendingOperation)

                history.put(OWNER, FIRST, pending.copy(pendingOperation = null))
                assertEquals(listOf(FIRST, SECOND), history.load(OWNER).keys.toList())
                history.remove(OWNER, SECOND)
            } finally {
                history.close()
            }

            val reopened = LocalReviewHistory(open()) { LEGACY }
            try {
                val restored = reopened.load(OWNER)
                assertEquals(listOf(FIRST), restored.keys.toList())
                assertNull(restored.getValue(FIRST).pendingOperation)

                reopened.clear(OWNER)
                assertTrue(reopened.load(OWNER).isEmpty())
                assertEquals(listOf(FIRST, SECOND), reopened.load(OTHER).keys.toList())
            } finally {
                reopened.close()
            }
        } finally {
            Files.deleteIfExists(path)
        }
    }

    @Test
    fun failedMigrationRollsBackRowsAndCanBeRetried() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = HistoryDatabase.Schema)
        val rows = SqlHistoryRows { driver }
        try {
            driver.execute(null, FAIL_SECOND, 0)
            assertFailsWith<java.sql.SQLException> { rows.migrate(OWNER, mapOf(FIRST to FIRST, SECOND to SECOND)) }
            assertNull(rows.read(OWNER))
            assertTrue(HistoryDatabase(driver).historyQueries.records(OWNER).executeAsList().isEmpty())

            driver.execute(null, DROP_TRIGGER, 0)
            rows.migrate(OWNER, mapOf(SECOND to SECOND))
            assertEquals(listOf(SECOND), rows.read(OWNER))
        } finally {
            rows.close()
        }
    }

    private companion object {
        const val PREFIX = "review"
        const val SUFFIX = ".db"
        const val JDBC = "jdbc:sqlite:"
        const val OWNER = "owner"
        const val OTHER = "other"
        const val FIRST = "a"
        const val SECOND = "b"
        const val LEGACY = """[{"id":"a","x":1,"y":0,"actions":["skip"],"pending":true},
            {"id":"b","x":1,"y":0,"actions":["skip"]}]"""
        const val FAIL_SECOND = """CREATE TRIGGER fail BEFORE INSERT ON decision WHEN NEW.track = 'b'
            BEGIN SELECT RAISE(ABORT, 'failed'); END"""
        const val DROP_TRIGGER = "DROP TRIGGER fail"
    }
}
