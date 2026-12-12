package ru.linew.spotify.organiser.reviewcore

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import ru.linew.spotify.organiser.fixtures.ReviewFixtures.exampleTracks
import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.network.spotifyWebClient
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLibraryMetadata
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.presentation.ApplySelection
import ru.linew.spotify.organiser.reviewcore.presentation.AssignGesture
import ru.linew.spotify.organiser.reviewcore.presentation.DefaultReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.HoldCard
import ru.linew.spotify.organiser.reviewcore.presentation.RetryReviewWrite
import ru.linew.spotify.organiser.reviewcore.presentation.SwipeCard
import ru.linew.spotify.organiser.reviewcore.presentation.SyncState
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview
import kotlin.test.Test
import kotlin.test.assertEquals

class SpotifyReviewWriteTest {
    @Test
    fun retryAfterRestartAndUndoPreserveExistingPlaylistMembership() = runTest {
        val track = exampleTracks.first().copy(id = "test123")
        val uri = "spotify:track:test123"
        val members = mutableSetOf("old")
        val writes = mutableListOf<String>()
        var rejectUnlike = true
        val raw = HttpClient(
            MockEngine { request ->
                val path = request.url.encodedPath
                val list = path.split('/').getOrNull(3)
                when {
                    path == "/v1/me" -> respond("""{"id":"owner"}""")
                    path == "/v1/me/playlists" -> respond(
                        """{"items":[{"id":"old","name":"Old","owner":{"id":"owner"}},
                        {"id":"new","name":"New","owner":{"id":"owner"}}],"next":null}"""
                    )
                    path == "/v1/me/library" -> {
                        assertEquals(uri, request.url.parameters["uris"])
                        if (rejectUnlike) {
                            rejectUnlike = false
                            respond("", HttpStatusCode.ServiceUnavailable)
                        } else {
                            writes += request.method.value
                            respond("")
                        }
                    }
                    request.method == HttpMethod.Get -> {
                        val items = if (list in members) """{"item":{"uri":"$uri"}}""" else ""
                        respond("""{"items":[$items],"next":null}""")
                    }
                    else -> {
                        assertEquals("/v1/playlists/new/items", path)
                        val add = request.method == HttpMethod.Post
                        val expected = if (add) """{"uris":["$uri"]}""" else """{"items":[{"uri":"$uri"}]}"""
                        assertEquals(expected, (request.body as TextContent).text)
                        if (add) members.add("new") else members.remove("new")
                        writes += "${request.method.value} new"
                        respond("""{"snapshot_id":"snapshot"}""")
                    }
                }
            }
        )
        val client = raw.spotifyWebClient { "token" }
        try {
            val meta = SpotifyLibraryMetadata(SpotifyLibraryApi(client))
            val saved = mutableMapOf<String, String>()
            val prefs = LocalReviewSettings({ null }, {}, live = true)
            fun store() = DefaultReviewStore(
                prefs,
                LikedTracksRepository { TrackPage(listOf(track), 1, null) },
                metadata = meta,
                writer = meta,
                storage = ReviewStorage(LocalReviewHistory(saved::get, saved::put))
            )
            val original = store()
            original.loadPage(0)
            original.loadPlaylists()
            original.dispatch(AssignGesture(Direction.East, SpotifyPlaylist("new")))
            original.dispatch(AssignGesture(Direction.West, SpotifyPlaylist("old")))
            original.dispatch(HoldCard)
            for (dir in listOf(Direction.East, Direction.West, Direction.South)) original.dispatch(SwipeCard(dir))
            original.dispatch(ApplySelection)
            assertEquals(SyncState.Failed(SyncOperation.Save), original.state.value.sync)
            assertEquals(null, original.state.value.track)
            assertEquals(1, original.state.value.deck.history.size)
            assertEquals(listOf("POST new"), writes)
            val restored = store()
            restored.loadPage(0)
            restored.dispatch(RetryReviewWrite)
            assertEquals(SyncState.Idle, restored.state.value.sync)
            assertEquals(1, restored.state.value.deck.history.size)
            restored.dispatch(UndoReview)
            assertEquals(listOf("POST new", "DELETE", "DELETE new", "PUT"), writes)
            assertEquals(setOf("old"), members)
            assertEquals(track, restored.state.value.track)
        } finally {
            client.close()
            raw.close()
        }
    }

    @Test
    fun collectionStaysInImportUntilEveryPageIsAvailable() = runTest {
        val first = (1..15).map { exampleTracks.first().copy(id = it.toString()) }
        val store = DefaultReviewStore(
            LocalReviewSettings({ null }, {}),
            LikedTracksRepository { offset ->
                if (offset == 0) {
                    TrackPage(first, 17, 15)
                } else {
                    TrackPage(listOf(first.last(), first.first().copy(id = "16")), 17, null)
                }
            }
        )
        store.loadPage(0)
        assertEquals(first, store.state.value.deck.tracks)
        assertEquals(null, store.state.value.track)
        assertEquals(15, store.state.value.library.requestedOffset)
        store.loadPage(15)
        assertEquals((1..16).map(Int::toString).toSet(), store.state.value.deck.tracks.map { it.id }.toSet())
        assertEquals(16, store.state.value.deck.total)
        assertEquals(0, store.state.value.deck.history.size)
    }

    @Test
    fun queuedSwipesAdvanceWhileTheFirstSpotifyRequestIsSuspended() = runTest {
        val sending = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val requests = mutableListOf<String>()
        val raw = HttpClient(
            MockEngine { request ->
                requests += requireNotNull(request.url.parameters["uris"])
                sending.complete(Unit)
                release.await()
                respond("")
            }
        )
        val client = raw.spotifyWebClient { "fixture" }
        try {
            val meta = SpotifyLibraryMetadata(SpotifyLibraryApi(client))
            val tracks = exampleTracks.mapIndexed { index, track -> track.copy(id = "track$index") }
            val store = DefaultReviewStore(
                LocalReviewSettings({ null }, {}),
                initialTracks = tracks,
                writer = meta,
            )
            val first = launch(start = CoroutineStart.UNDISPATCHED) { store.dispatch(SwipeCard(Direction.South)) }
            sending.await()
            assertEquals(tracks.last(), store.state.value.track)
            store.dispatch(SwipeCard(Direction.South))
            assertEquals(2, store.state.value.deck.history.size)
            assertEquals(null, store.state.value.track)
            release.complete(Unit)
            first.join()
            assertEquals(tracks.map { "spotify:track:" + it.id }, requests)
            assertEquals(SyncState.Idle, store.state.value.sync)
        } finally {
            release.complete(Unit)
            client.close()
            raw.close()
        }
    }
}
