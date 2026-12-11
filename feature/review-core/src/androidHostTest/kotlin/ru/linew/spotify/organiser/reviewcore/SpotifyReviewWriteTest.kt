package ru.linew.spotify.organiser.reviewcore

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.network.spotifyWebClient
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLibraryMetadata
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.domain.exampleTracks
import ru.linew.spotify.organiser.reviewcore.presentation.ApplySelection
import ru.linew.spotify.organiser.reviewcore.presentation.AssignGesture
import ru.linew.spotify.organiser.reviewcore.presentation.HoldCard
import ru.linew.spotify.organiser.reviewcore.presentation.RetryReviewWrite
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.SwipeCard
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
            fun store() = ReviewStore(
                prefs,
                LikedTracksRepository { TrackPage(listOf(track), 1, null) },
                metadata = meta,
                writer = meta,
                progress = LocalReviewHistory(saved::get, saved::put)
            )
            val original = store()
            original.loadPage(0)
            original.loadPlaylists()
            original.dispatch(AssignGesture(Direction.East, SpotifyPlaylist("new")))
            original.dispatch(AssignGesture(Direction.West, SpotifyPlaylist("old")))
            original.dispatch(ToggleGesture(Direction.East))
            original.dispatch(ToggleGesture(Direction.West))
            original.perform(HoldCard)
            for (dir in listOf(Direction.East, Direction.West, Direction.South)) original.perform(SwipeCard(dir))
            original.perform(ApplySelection)
            assertTrue(original.state.value.writeFailed)
            assertEquals(track, original.state.value.track)
            assertEquals(listOf("POST new"), writes)
            val restored = store()
            restored.loadPage(0)
            restored.perform(RetryReviewWrite)
            assertFalse(restored.state.value.writeFailed)
            assertEquals(1, restored.state.value.history.size)
            restored.perform(UndoReview)
            assertEquals(listOf("POST new", "DELETE", "DELETE new", "PUT"), writes)
            assertEquals(setOf("old"), members)
            assertEquals(track, restored.state.value.track)
        } finally {
            client.close()
            raw.close()
        }
    }

    @Test
    fun firstPageAppearsBeforePrefetchAndKeepsItsOrderWhenNextPageArrives() = runTest {
        val first = (1..15).map { exampleTracks.first().copy(id = it.toString()) }
        val store = ReviewStore(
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
        val order = store.state.value.tracks
        assertEquals(first.toSet(), order.toSet())
        assertEquals(null, store.state.value.requestedOffset)
        repeat(12) { store.perform(SwipeCard(Direction.North)) }
        assertEquals(15, store.state.value.requestedOffset)
        store.loadPage(15)
        assertEquals(order, store.state.value.tracks.take(15))
        assertEquals(16, store.state.value.total)
        assertEquals(12, store.state.value.history.size)
    }
}
