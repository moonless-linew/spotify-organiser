package ru.linew.spotify.organiser.reviewcore

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import ru.linew.spotify.organiser.fixtures.ReviewFixtures
import ru.linew.spotify.organiser.fixtures.ReviewFixtures.exampleTracks
import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.network.spotifyWebClient
import ru.linew.spotify.organiser.reviewcore.data.LocalLikedTracks
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewHistory
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLibraryMetadata
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLikedTracks
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistInfo
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.presentation.ApplySelection
import ru.linew.spotify.organiser.reviewcore.presentation.AssignGesture
import ru.linew.spotify.organiser.reviewcore.presentation.DefaultReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.HoldCard
import ru.linew.spotify.organiser.reviewcore.presentation.RestartReview
import ru.linew.spotify.organiser.reviewcore.presentation.RetryLibrary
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
                DefaultReviewStore(prefs, metadata = SpotifyLibraryMetadata(SpotifyLibraryApi(web)))
            store.loadPlaylists()
            assertEquals(listOf("0", "50"), offsets)
            assertEquals(
                listOf(SpotifyPlaylist("a"), SpotifyPlaylist("b")),
                store.state.value.settings.catalog.playlistActions,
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
            assertTrue(store.state.value.settings.catalog.spotifyPlaylists.isEmpty())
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
        val store = DefaultReviewStore(prefs, metadata = metadata)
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
            DefaultReviewStore(
                preferences,
                LikedTracksRepository { TrackPage(exampleTracks, 2, null) },
                metadata = metadata,
                storage = ReviewStorage(history),
            )

        val initial = open()
        initial.loadPage(0)
        val reviewed = initial.state.value.track!!
        val exit = SwipeVector(-.8f, -.6f)
        initial.dispatch(SwipeCard(Direction.North, exit))
        val restored = open()
        restored.loadPage(0)
        assertNotEquals(reviewed, restored.state.value.track)
        assertEquals(exit, restored.state.value.deck.history.single().exit)
        assertEquals(
            mapOf<Action, Direction?>(SkipTrack to Direction.North),
            restored.state.value.deck.history.single().gestures,
        )
        account = "second"
        val other = open()
        other.loadPage(0)
        assertTrue(other.state.value.deck.history.isEmpty())
        restored.dispatch(UndoReview)
        assertEquals(reviewed, restored.state.value.track)
        assertTrue(history.load("first").isEmpty())
        restored.dispatch(SwipeCard(Direction.South))
        restored.dispatch(RestartReview)
        assertTrue(history.load("first").isEmpty())
    }

    @Test
    fun cachedCollectionChecksOnlyNewPagesAndPreservesTheCurrentCard() = runTest {
        val disk = mutableMapOf<String, String>()
        val storage = ReviewStorage(
            LocalReviewHistory(disk::get, disk::put),
            LocalLikedTracks(disk::get, disk::put),
        )
        var account = "alice"
        val metadata = object : LibraryMetadataRepository {
            override suspend fun accountId() = account
            override suspend fun playlists() = emptyMap<String, PlaylistInfo>()
        }
        val track = exampleTracks.first().copy(sampleCover = null, genre = null)
        fun song(id: String, time: Long) = track.copy(id = id, addedAt = time)
        val original = listOf(song("a", 2), song("b", 1))
        fun store(source: LikedTracksRepository) = DefaultReviewStore(
            preferences,
            source,
            metadata = metadata,
            storage = storage
        )
        // A previous app version kept decisions, but had no library snapshot.
        val oldTrack = track.copy(id = "old-unliked")
        val oldDecision = ReviewedCard(mapOf(RemoveLike to Direction.South), SwipeVector.up, track = oldTrack)
        storage.history.put(account, oldTrack.id, oldDecision)
        val first = store { TrackPage(original, 2, null) }
        first.loadPage(0)
        first.dispatch(SwipeCard(Direction.North))
        val restoredCard = first.state.value.track!!.id
        var fail = true
        val offsets = mutableListOf<Int>()
        val second = store { offset ->
            offsets += offset
            when (offset) {
                0 -> TrackPage(listOf(song("new", 3), original.first().copy(firstArtist = "Artist, Jr.")), 4, 2)
                2 -> {
                    if (fail) error("Interrupted")
                    TrackPage(listOf(song("same-second", 2), original.last()), 4, 4)
                }
                else -> error("Read beyond the saved timestamp")
            }
        }
        second.loadPage(0)
        assertEquals(restoredCard, second.state.value.track?.id)
        second.loadPage(2)
        assertNotNull(second.state.value.library.error)
        assertEquals(original + oldTrack, storage.library!!.load(account))
        second.dispatch(RetryLibrary)
        fail = false
        second.loadPage(2)
        assertEquals(listOf(0, 2, 2), offsets)
        assertEquals("Artist, Jr.", second.state.value.deck.tracks.single { it.id == "a" }.firstArtist)
        assertNull(second.state.value.library.requestedOffset)
        assertEquals(restoredCard, second.state.value.track?.id)
        assertEquals(5, second.state.value.deck.tracks.distinctBy { it.id }.size)
        assertEquals(2, second.state.value.deck.history.size)
        second.dispatch(RestartReview)
        assertTrue(second.state.value.deck.history.isEmpty())
        val reopened = store { TrackPage(listOf(song("new", 3), original.first()), 4, 2) }
        reopened.loadPage(0)
        assertNull(reopened.state.value.library.requestedOffset)
        assertEquals(5, reopened.state.value.deck.tracks.size)
        assertTrue(reopened.state.value.deck.tracks.any { it.id == oldTrack.id })
        assertTrue(reopened.state.value.deck.history.isEmpty())
        account = "bob"
        val other = store { TrackPage(emptyList(), 0, null) }
        other.loadPage(0)
        assertTrue(other.state.value.deck.tracks.isEmpty())
    }

    @Test
    fun multiSelectionRemembersEachGestureAndReadsOlderHistory() = runTest {
        val saved = """[{"id":"legacy","x":1,"y":0,"actions":["skip"]}]"""
        val disk = mutableMapOf("account" to saved)
        val repository = LocalReviewHistory(disk::get, disk::put)
        val old = repository.load("account")
        assertEquals(mapOf<Action, Direction?>(SkipTrack to null), old.getValue("legacy").gestures)
        val store = DefaultReviewStore(ReviewFixtures.preferences(), initialTracks = exampleTracks)
        store.dispatch(HoldCard)
        store.dispatch(SwipeCard(Direction.East))
        store.dispatch(SwipeCard(Direction.South))
        store.dispatch(ApplySelection)
        val result = store.state.value.deck.history.single()
        assertEquals(listOf(Direction.East, Direction.South), result.gestures.values.toList())
        repository.put("account", "new", result)
        assertEquals(result, repository.load("account").getValue("new"))
        store.dispatch(UndoReview)
        assertTrue(store.state.value.deck.history.isEmpty())
    }

    @Test
    fun realDeckMapsPagesAndRetriesWithoutLosingDecisions() = runTest {
        val offsets = mutableListOf<Int>()
        val song =
            """{"id":"a","name":"First","duration_ms":61010,"artists":[{"name":"Tyler, The Creator"},{"name":"Two"}],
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
                    "items":[{"track":null},{"added_at":"2025-01-02T03:04:05Z","track":$song}]}"""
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
            val store = DefaultReviewStore(preferences, SpotifyLikedTracks(SpotifyLibraryApi(client)))
            assertNull(store.state.value.track)
            store.loadPage(store.state.value.library.requestedOffset!!)
            assertNull(store.state.value.track)
            assertEquals(1, store.state.value.deck.tracks.size)
            store.loadPage(store.state.value.library.requestedOffset!!)
            assertNotNull(store.state.value.library.error)
            assertNull(store.state.value.library.requestedOffset)
            store.dispatch(RetryLibrary)
            store.loadPage(store.state.value.library.requestedOffset!!)
            assertEquals(listOf(0, 2, 2), offsets)
            assertEquals(2, store.state.value.deck.total)
            val track = store.state.value.deck.tracks.single { it.id == "a" }
            assertEquals("First", track.title)
            assertEquals("Tyler, The Creator, Two", track.artist)
            assertEquals("Tyler, The Creator", track.firstArtist)
            assertEquals("1:01", track.duration)
            assertEquals(1735787045000L, track.addedAt)
            assertEquals("https://i.scdn.co/image/example", track.coverUrl)
            assertNull(track.genre)
            val first = store.state.value.track
            store.dispatch(SwipeCard(Direction.North))
            assertNotEquals(first, store.state.value.track)
            assertNull(store.state.value.library.nextOffset)
            store.dispatch(UndoReview)
            assertEquals(first, store.state.value.track)
        } finally {
            client.close()
            transport.close()
        }
    }
}
