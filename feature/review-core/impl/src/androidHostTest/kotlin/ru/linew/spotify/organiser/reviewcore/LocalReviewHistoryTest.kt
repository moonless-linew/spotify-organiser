package ru.linew.spotify.organiser.reviewcore

import ru.linew.spotify.organiser.fixtures.ReviewFixtures.exampleTracks
import ru.linew.spotify.organiser.reviewcore.data.HistoryRows
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

class LocalReviewHistoryTest {
    @Test
    fun oneSwipeSerializesOnlyTheChangedDecision() {
        val rows = RecordingRows()
        val history = LocalReviewHistory(rows) { null }
        history.load(OWNER)
        val track = exampleTracks.first()
        val decision = ReviewedCard(mapOf(SkipTrack to Direction.North), SwipeVector.up, track)

        repeat(LIBRARY_SIZE) { history.put(OWNER, it.toString(), decision) }
        rows.writes.clear()
        history.put(OWNER, track.id, decision)
        assertEquals(listOf(track.id), rows.writes.keys.toList())
        assertTrue(rows.writes.getValue(track.id).encodeToByteArray().size < MAX_BYTES)

        rows.writes.clear()
        history.put(OWNER, track.id, decision.copy(pendingOperation = SyncOperation.Undo))
        assertEquals(listOf(track.id), rows.writes.keys.toList())
    }

    @Test
    fun failedWebMigrationCanResumeWithoutResurrectingClearedHistory() {
        val disk = mutableMapOf(OWNER to LEGACY)
        var fail = true
        val history = LocalReviewHistory(disk::get) { key, payload ->
            check(!fail || disk.size == 1)
            disk[key] = payload
        }

        assertFails { history.load(OWNER) }
        assertEquals(LEGACY, disk[OWNER])
        fail = false

        val saved = history.load(OWNER)
        assertEquals(listOf(FIRST, SECOND), saved.keys.toList())
        history.remove(OWNER, FIRST)
        assertEquals(listOf(SECOND), history.load(OWNER).keys.toList())
        history.clear(OWNER)
        assertTrue(LocalReviewHistory(disk::get, disk::put).load(OWNER).isEmpty())
    }

    private class RecordingRows : HistoryRows {
        val writes = mutableMapOf<String, String>()

        override fun read(account: String): List<String> = emptyList()
        override fun migrate(account: String, entries: Map<String, String>) = error(UNEXPECTED)
        override fun remove(account: String, id: String) = error(UNEXPECTED)
        override fun clear(account: String) = error(UNEXPECTED)

        override fun put(account: String, id: String, payload: String) {
            writes[id] = payload
        }
    }

    private companion object {
        const val OWNER = "owner"
        const val LIBRARY_SIZE = 2_000
        const val MAX_BYTES = 512
        const val FIRST = "a"
        const val SECOND = "b"
        const val LEGACY = """[{"id":"a","x":1,"y":0,"actions":["skip"]},
            {"id":"b","x":1,"y":0,"actions":["skip"]}]"""
        const val UNEXPECTED = "Unexpected change"
    }
}
