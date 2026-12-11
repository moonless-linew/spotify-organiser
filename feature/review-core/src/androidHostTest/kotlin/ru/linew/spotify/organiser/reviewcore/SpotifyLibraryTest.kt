package ru.linew.spotify.organiser.reviewcore

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.network.spotifyWebClient
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLibraryMetadata
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLikedTracks
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistInfo
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.domain.exampleTracks
import ru.linew.spotify.organiser.reviewcore.presentation.ApplySelection
import ru.linew.spotify.organiser.reviewcore.presentation.AssignGesture
import ru.linew.spotify.organiser.reviewcore.presentation.HoldCard
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.RetryLibrary
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.SwipeCard
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpotifyLibraryTest {
    private val preferences = LocalReviewSettings({ null }, {})

    @Test
    fun spotifyPlaylistsKeepTheirIdentityAcrossPagesAndSettingsReload() = runTest {
        val offsets = mutableListOf<String>()
        val raw =
            HttpClient(
                MockEngine { request ->
                    assertEquals("Bearer fixture", request.headers[HttpHeaders.Authorization])
                    if (request.url.encodedPath == "/v1/me") {
                        return@MockEngine respond("""{"account_id":"stable","id":"me"}""")
                    }
                    assertEquals("/v1/me/playlists", request.url.encodedPath)
                    offsets += requireNotNull(request.url.parameters["offset"])
                    if (offsets.size == 1) {
                        respond(
                            """{"next":"https://api.spotify.com/v1/me/playlists?offset=50",
                "items":[null,{"id":"a","name":"Jazz","owner":{"id":"me","display_name":"Ella"}}]}"""
                        )
                    } else {
                        respond(
                            """{"next":null,"items":[{"id":"c","name":"Other","collaborative":true,"owner":{"id":"other","display_name":"Ella"}},
                {"id":"unknown","name":"Unknown"},{"id":"b","name":"Jazz","owner":{"id":"me"}}]}"""
                        )
                    }
                }
            )
        val web = raw.spotifyWebClient { "fixture" }
        try {
            var settings: String? = null
            val prefs = LocalReviewSettings({ settings }, { settings = it }, live = true)
            val store =
                ReviewStore(prefs, metadata = SpotifyLibraryMetadata(SpotifyLibraryApi(web)))
            store.loadPlaylists()
            assertEquals(listOf("0", "50"), offsets)
            assertEquals(
                listOf(SpotifyPlaylist("a"), SpotifyPlaylist("b")),
                store.state.value.settings.playlistActions,
            )
            val bindings = store.state.value.settings.bindings
            val cardinal = setOf(Direction.North, Direction.South, Direction.West, Direction.East)
            assertEquals(cardinal, bindings.filterValues { it.enabled }.keys)
            assertEquals(
                setOf(SpotifyPlaylist("a"), SpotifyPlaylist("b")),
                setOf(bindings.getValue(Direction.West).action, bindings.getValue(Direction.East).action)
            )
            assertEquals(bindings, prefs.load().bindings)
            store.dispatch(AssignGesture(Direction.North, SpotifyPlaylist("b")))
            assertEquals(
                SpotifyPlaylist("b"),
                prefs.load().bindings.getValue(Direction.North).action,
            )
            store.clearSession()
            assertTrue(store.state.value.settings.spotifyPlaylists.isEmpty())
        } finally {
            web.close()
            raw.close()
        }
    }

    @Test
    fun missingPlaylistDefaultsFillAsOwnedPlaylistsAppearAndRespectManualChanges() = runTest {
        var saved: String? = null
        val prefs = LocalReviewSettings({ saved }, { saved = it }, live = true)
        val catalog = mutableMapOf<String, PlaylistInfo>()
        val metadata = object : LibraryMetadataRepository {
            override suspend fun accountId() = "owner"
            override suspend fun playlists() = catalog.toMap()
        }
        val store = ReviewStore(prefs, metadata = metadata)
        fun side(direction: Direction) = store.state.value.settings.bindings.getValue(direction)
        store.loadPlaylists()
        assertEquals(false, side(Direction.West).enabled)
        catalog["one"] = PlaylistInfo("First", "owner")
        store.loadPlaylists(refresh = true)
        assertEquals(SpotifyPlaylist("one"), side(Direction.West).action)
        assertEquals(false, side(Direction.East).enabled)
        catalog["two"] = PlaylistInfo("Second", "owner")
        store.loadPlaylists(refresh = true)
        assertEquals(SpotifyPlaylist("two"), side(Direction.East).action)
        store.dispatch(ToggleGesture(Direction.West))
        store.loadPlaylists(refresh = true)
        assertEquals(false, side(Direction.West).enabled)
        assertEquals(side(Direction.West), prefs.load().bindings.getValue(Direction.West))
    }

    @Test
    fun restoredDecisionsPreserveUndoDirectionAndStayWithTheirSpotifyAccount() = runTest {
        val local = mutableMapOf<String, String>()
        val history = LocalReviewHistory(local::get) { id, value -> local[id] = value }
        var account = "first"
        val metadata =
            object : LibraryMetadataRepository {
                override suspend fun accountId() = account

                override suspend fun playlists() = emptyMap<String, PlaylistInfo>()
            }
        fun open() =
            ReviewStore(
                preferences,
                LikedTracksRepository { TrackPage(exampleTracks, 2, null) },
                metadata = metadata,
                progress = history,
            )

        val initial = open()
        initial.loadPage(0)
        val reviewed = initial.state.value.track!!
        val exit = SwipeVector(-.8f, -.6f)
        initial.dispatch(SwipeCard(Direction.North, exit))
        val restored = open()
        restored.loadPage(0)
        assertNotEquals(reviewed, restored.state.value.track)
        assertEquals(exit, restored.state.value.history.single().exit)
        assertEquals(
            mapOf<Action, Direction?>(SkipTrack to Direction.North),
            restored.state.value.history.single().gestures,
        )
        account = "second"
        val other = open()
        other.loadPage(0)
        assertTrue(other.state.value.history.isEmpty())
        restored.dispatch(UndoReview)
        assertEquals(reviewed, restored.state.value.track)
        assertTrue(history.load("first").isEmpty())
        restored.dispatch(SwipeCard(Direction.South))
        restored.dispatch(RestartReview)
        assertTrue(history.load("first").isEmpty())
    }

    @Test
    fun multiSelectionRemembersEachGestureAndReadsOlderHistory() = runTest {
        var saved = """[{"id":"legacy","x":1,"y":0,"actions":["skip"]}]"""
        val repository = LocalReviewHistory({ saved }) { _, raw -> saved = raw }
        val old = repository.load("account")
        assertEquals(mapOf<Action, Direction?>(SkipTrack to null), old.getValue("legacy").gestures)
        val store = ReviewStore(preferences, initialTracks = exampleTracks)
        store.dispatch(HoldCard)
        store.dispatch(SwipeCard(Direction.East))
        store.dispatch(SwipeCard(Direction.South))
        store.dispatch(ApplySelection)
        val result = store.state.value.history.single()
        assertEquals(listOf(Direction.East, Direction.South), result.gestures.values.toList())
        repository.save("account", old + ("new" to result))
        assertEquals(result, repository.load("account").getValue("new"))
        store.dispatch(UndoReview)
        assertTrue(store.state.value.history.isEmpty())
    }

    @Test
    fun realDeckMapsPagesAndRetriesWithoutLosingDecisions() = runTest {
        val offsets = mutableListOf<Int>()
        val song =
            """{"id":"a","name":"First","duration_ms":61010,"artists":[{"name":"One"},{"name":"Two"}],
            "album":{"images":[{"url":"https://i.scdn.co/image/example"}]}}"""
        val transport =
            HttpClient(
                MockEngine { request ->
                    assertEquals(
                        "https://api.spotify.com/v1/me/tracks",
                        request.url.toString().substringBefore('?'),
                    )
                    assertEquals(HttpMethod.Get, request.method)
                    assertEquals("50", request.url.parameters["limit"])
                    assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
                    offsets += request.url.parameters["offset"]!!.toInt()
                    when (offsets.size) {
                        1 ->
                            respond(
                                """{"total":3,"next":"https://api.spotify.com/v1/me/tracks?offset=2&limit=50",
                    "items":[{"track":null},{"track":$song}]}"""
                            )
                        2 ->
                            respond(
                                "",
                                HttpStatusCode.TooManyRequests,
                                headersOf("Retry-After", "2"),
                            )
                        else ->
                            respond(
                                """{"total":3,"next":null,"items":[{"track":$song},
                    {"track":{"id":"b","name":"Second","duration_ms":9000,"artists":[]}}]}"""
                            )
                    }
                }
            )
        val client = transport.spotifyWebClient { "test-token" }
        try {
            val store = ReviewStore(preferences, SpotifyLikedTracks(SpotifyLibraryApi(client)))
            assertNull(store.state.value.track)
            store.loadPage(store.state.value.requestedOffset!!)
            assertNull(store.state.value.track)
            assertEquals(1, store.state.value.tracks.size)
            store.loadPage(store.state.value.requestedOffset!!)
            assertNotNull(store.state.value.loadError)
            assertNull(store.state.value.requestedOffset)
            store.dispatch(RetryLibrary)
            store.loadPage(store.state.value.requestedOffset!!)
            assertEquals(listOf(0, 2, 2), offsets)
            assertEquals(2, store.state.value.total)
            val track = store.state.value.tracks.single { it.id == "a" }
            assertEquals("First", track.title)
            assertEquals("One, Two", track.artist)
            assertEquals("1:01", track.duration)
            assertEquals("https://i.scdn.co/image/example", track.coverUrl)
            assertNull(track.genre)
            val first = store.state.value.track
            store.dispatch(SwipeCard(Direction.North))
            assertNotEquals(first, store.state.value.track)
            assertNull(store.state.value.nextOffset)
            store.dispatch(UndoReview)
            assertEquals(first, store.state.value.track)
        } finally {
            client.close()
            transport.close()
        }
    }
}
