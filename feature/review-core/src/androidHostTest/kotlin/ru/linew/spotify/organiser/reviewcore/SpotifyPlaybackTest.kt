package ru.linew.spotify.organiser.reviewcore

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import ru.linew.spotify.organiser.network.SpotifyPlaybackApi
import ru.linew.spotify.organiser.network.spotifyWebClient
import ru.linew.spotify.organiser.reviewcore.data.LocalLikedTracks
import ru.linew.spotify.organiser.reviewcore.data.SpotifyTrackPlayer
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackConfirmed
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackFailure
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackUnconfirmed
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.playback_consent
import ru.linew.spotify.organiser.strings.playback_device
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpotifyPlaybackTest {
    @Test
    fun startsOnlyTheRequestedTrackOnTheActiveDeviceAtAQuarterOfItsDuration() = runTest {
        val track = Track("Title", "Artist", "3:01", "id1", durationMs = 181_719L)
        var response = HttpStatusCode.NoContent
        var calls = 0
        var readsAfterStart = 0
        val transport = HttpClient(
            MockEngine { request ->
                if (request.method == HttpMethod.Get) {
                    assertEquals("/v1/me/player", request.url.encodedPath)
                    if (calls == 1 && response == HttpStatusCode.NoContent && ++readsAfterStart >= 2) {
                        return@MockEngine respond("""{"item":{"type":"track","id":"id1"},"is_playing":true}""")
                    }
                    return@MockEngine respond("", HttpStatusCode.NoContent)
                }
                calls++
                assertEquals(HttpMethod.Put, request.method)
                assertEquals("https://api.spotify.com/v1/me/player/play", request.url.toString())
                assertEquals("Bearer fixture", request.headers[HttpHeaders.Authorization])
                assertEquals(
                    Json.parseToJsonElement("""{"uris":["spotify:track:id1"],"position_ms":45429}"""),
                    Json.parseToJsonElement((request.body as TextContent).text)
                )
                respond("", response)
            }
        )
        val client = transport.spotifyWebClient { "fixture" }
        try {
            var consent = false
            val player = SpotifyTrackPlayer(SpotifyPlaybackApi(client)) { consent }
            assertEquals(PlaybackFailure(ResourceText(Res.string.playback_consent)), player.setPlaying(track, true))
            assertEquals(0, calls)
            consent = true
            assertEquals(PlaybackConfirmed, player.setPlaying(track, true))
            assertEquals(2, readsAfterStart)
            response = HttpStatusCode.NotFound
            assertEquals(PlaybackFailure(ResourceText(Res.string.playback_device)), player.setPlaying(track, true))
            assertEquals(2, calls)
        } finally {
            client.close()
            transport.close()
        }
    }

    @Test
    fun readsTheActiveTrackAndOnlyPausesOrResumesTheMatchingDevice() = runTest {
        var id = "one"
        var playing = true
        val commands = mutableListOf<String>()
        val transport = HttpClient(
            MockEngine { request ->
                when (request.method) {
                    HttpMethod.Get -> respond(
                        """{"item":{"type":"track","id":"$id"},"is_playing":$playing,"device":{"id":"speaker"}}"""
                    )
                    HttpMethod.Put -> {
                        assertEquals("speaker", request.url.parameters["device_id"])
                        commands += request.url.encodedPath
                        playing = request.url.encodedPath.endsWith("/play")
                        respond("", HttpStatusCode.NoContent)
                    }
                    else -> error("Unexpected request")
                }
            }
        )
        val client = transport.spotifyWebClient { "fixture" }
        try {
            val player = SpotifyTrackPlayer(SpotifyPlaybackApi(client)) { true }
            val track = Track("Song", "Artist", "3:00", "one")
            assertEquals("one", player.status().playingId)
            assertEquals(PlaybackConfirmed, player.setPlaying(track, false))
            assertNull(player.status().playingId)
            assertEquals(PlaybackConfirmed, player.setPlaying(track, true))
            id = "other"
            playing = true
            assertEquals(PlaybackUnconfirmed, player.setPlaying(track, false))
            assertEquals(listOf("/v1/me/player/pause", "/v1/me/player/play"), commands)
        } finally {
            client.close()
            transport.close()
        }
    }

    @Test
    fun pauseOfARelinkedRecordingWaitsForSpotifyToStop() = runTest {
        var pauseSent = false
        var reads = 0
        val transport = HttpClient(
            MockEngine { request ->
                if (request.method == HttpMethod.Put) {
                    assertEquals("/v1/me/player/pause", request.url.encodedPath)
                    pauseSent = true
                    respond("", HttpStatusCode.NoContent)
                } else {
                    val playing = !pauseSent || ++reads < 2
                    respond(
                        """{"item":{"type":"track","id":"local","linked_from":{"id":"original"}},
                            "is_playing":$playing}"""
                    )
                }
            }
        )
        val client = transport.spotifyWebClient { "fixture" }
        try {
            val player = SpotifyTrackPlayer(SpotifyPlaybackApi(client)) { true }
            assertEquals("original", player.status().originalId)
            assertEquals(PlaybackConfirmed, player.setPlaying(Track("Song", "Artist", "3:00", "original"), false))
            assertEquals(2, reads)
        } finally {
            client.close()
            transport.close()
        }
    }

    @Test
    fun cachedDurationsWorkBeforeAndAfterTheUpgrade() = runTest {
        var raw = """[{"id":"id1","title":"Title","artist":"Artist","duration":"4:12"}]"""
        val cache = LocalLikedTracks({ raw }, { _, value -> raw = value })
        val old = cache.load("account")!!.single()
        assertEquals(63_000L, old.playbackStartMs)
        cache.save("account", listOf(old.copy(durationMs = 252_999)))
        assertEquals(63_249L, cache.load("account")!!.single().playbackStartMs)
    }
}
