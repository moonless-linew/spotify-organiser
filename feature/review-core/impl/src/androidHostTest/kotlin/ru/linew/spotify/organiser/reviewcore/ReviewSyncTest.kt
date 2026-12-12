package ru.linew.spotify.organiser.reviewcore

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import ru.linew.spotify.organiser.fixtures.ReviewFixtures.exampleTracks
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistInfo
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.presentation.DefaultReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.RetryReviewWrite
import ru.linew.spotify.organiser.reviewcore.presentation.SwipeCard
import ru.linew.spotify.organiser.reviewcore.presentation.SyncState
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReviewSyncTest {
    private val saved = mutableMapOf<String, String>()
    private var rejectSave = false
    private val history = LocalReviewHistory(saved::get) { id, value ->
        check(!rejectSave)
        saved[id] = value
    }

    private fun store(write: suspend (Boolean) -> Unit) = DefaultReviewStore(
        LocalReviewSettings({ null }, {}),
        LikedTracksRepository { TrackPage(exampleTracks, exampleTracks.size, null) },
        metadata = object : LibraryMetadataRepository {
            override suspend fun accountId() = "owner"
            override suspend fun playlists() = emptyMap<String, PlaylistInfo>()
        },
        writer = object : PlaylistWriter {
            override suspend fun setLiked(trackId: String, liked: Boolean) = write(liked)
            override suspend fun playlistOccurrences(id: String, trackId: String) = error("Unexpected lookup")
            override suspend fun setPlaylistTrack(id: String, trackId: String, add: Boolean) = error("Unexpected edit")
            override suspend fun createPrivatePlaylist(name: String) = error("Unexpected creation")
            override suspend fun renamePlaylist(id: String, name: String) = error("Unexpected rename")
            override suspend fun uploadCover(id: String, jpeg: ByteArray) = error("Unexpected upload")
        },
        storage = ReviewStorage(history),
    )

    @Test
    fun newSessionStartsWithoutSampleData() {
        val empty = DefaultReviewStore(LocalReviewSettings({ null }, {})).state.value

        assertTrue(empty.deck.tracks.isEmpty())
        assertTrue(empty.deck.history.isEmpty())
        assertTrue(empty.settings.catalog.playlistActions.isEmpty())
        assertTrue(empty.settings.catalog.spotifyPlaylists.isEmpty())
        assertTrue(empty.settings.bindings.values.none { it.action is LocalPlaylist })
        assertEquals(0, empty.deck.total)
    }

    @Test
    fun failedUndoRestoresTheCardAndRetriesAfterRestart() = runTest {
        val original = store { liked -> check(!liked) }
        original.loadPage(0)
        val first = original.state.value.track
        original.dispatch(SwipeCard(Direction.South))
        original.dispatch(UndoReview)

        assertEquals(SyncState.Failed(SyncOperation.Undo), original.state.value.sync)
        assertEquals(first, original.state.value.track)

        val writes = mutableListOf<Boolean>()
        val restored = store { writes += it }
        restored.loadPage(0)
        assertEquals(first, restored.state.value.track)
        assertEquals(SyncState.Failed(SyncOperation.Undo), restored.state.value.sync)
        restored.dispatch(SwipeCard(Direction.North))
        assertTrue(restored.state.value.deck.history.isEmpty())

        restored.dispatch(RetryReviewWrite)
        assertEquals(listOf(true), writes)
        assertEquals(SyncState.Idle, restored.state.value.sync)
        assertTrue(history.load("owner").isEmpty())
    }

    @Test
    fun aLocalOnlyDecisionCanBeRetriedAfterStorageFails() = runTest {
        val store = store { error("Skip must stay local") }
        store.loadPage(0)
        rejectSave = true
        store.dispatch(SwipeCard(Direction.North))
        assertEquals(SyncState.Failed(SyncOperation.Save), store.state.value.sync)

        rejectSave = false
        store.dispatch(RetryReviewWrite)
        assertTrue(store.state.value.canResetHistory)
        assertEquals(1, history.load("owner").size)
    }

    @Test
    fun localFailureDuringAnotherWriteWaitsForThatWriteToFinish() = runTest {
        val release = CompletableDeferred<Unit>()
        val store = store { release.await() }
        store.loadPage(0)
        val sending = launch(start = CoroutineStart.UNDISPATCHED) { store.dispatch(SwipeCard(Direction.South)) }

        rejectSave = true
        store.dispatch(SwipeCard(Direction.North))
        store.dispatch(RetryReviewWrite)
        assertEquals(SyncState.FinishingAfterFailure, store.state.value.sync)

        rejectSave = false
        release.complete(Unit)
        sending.join()
        assertEquals(SyncState.Failed(SyncOperation.Save), store.state.value.sync)

        store.dispatch(RetryReviewWrite)
        assertEquals(SyncState.Idle, store.state.value.sync)
        assertEquals(2, history.load("owner").size)
    }

    @Test
    fun changingSettingsDuringImportAndSigningOutDuringWriteRemainSafe() = runTest {
        val release = CompletableDeferred<Unit>()
        val store = store { release.await() }
        val before = store.state.value.settings.bindings.getValue(Direction.West)
        store.dispatch(ToggleGesture(Direction.West))
        assertEquals(!before.enabled, store.state.value.settings.bindings.getValue(Direction.West).enabled)

        store.loadPage(0)
        val sending = launch(start = CoroutineStart.UNDISPATCHED) { store.dispatch(SwipeCard(Direction.South)) }
        assertEquals(SyncState.Writing(SyncOperation.Save), store.state.value.sync)
        store.dispatch(UndoReview)
        store.dispatch(RestartReview)
        assertEquals(1, store.state.value.deck.history.size)

        store.clearSession()
        val cleared = store.state.value
        release.complete(Unit)
        sending.join()
        assertEquals(cleared, store.state.value)
    }
}
