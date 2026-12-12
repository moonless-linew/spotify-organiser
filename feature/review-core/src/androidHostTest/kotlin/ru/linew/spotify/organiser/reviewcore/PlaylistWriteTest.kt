package ru.linew.spotify.organiser.reviewcore

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.network.spotifyWebClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PlaylistWriteTest {
    @Test
    fun renameUpdatesOnlyTheNameOfTheSelectedPlaylist() = runTest {
        val transport = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Put, request.method)
                assertEquals("/v1/playlists/owned1", request.url.encodedPath)
                assertEquals("Bearer demo", request.headers[HttpHeaders.Authorization])
                val body = request.body as TextContent
                assertEquals(ContentType.Application.Json, body.contentType.withoutParameters())
                assertEquals(Json.parseToJsonElement("""{"name":"Late Soul"}"""), Json.parseToJsonElement(body.text))
                respond("")
            }
        )
        val client = transport.spotifyWebClient { "demo" }
        try {
            SpotifyLibraryApi(client).renamePlaylist("owned1", "Late Soul")
        } finally {
            client.close()
            transport.close()
        }
    }

    @Test
    fun createsPrivatePlaylistAndUploadsBase64Cover() = runTest {
        val methods = mutableListOf<HttpMethod>()
        val transport = HttpClient(
            MockEngine { request ->
                assertEquals("Bearer demo", request.headers[HttpHeaders.Authorization])
                methods += request.method
                val body = request.body as TextContent
                when (request.method) {
                    HttpMethod.Post -> {
                        assertEquals("/v1/me/playlists", request.url.encodedPath)
                        val fields = Json.parseToJsonElement(body.text).jsonObject
                        assertFalse(fields.getValue("public").jsonPrimitive.boolean)
                        assertEquals("Soul", fields.getValue("name").jsonPrimitive.content)
                        respond("""{"id":"owned1","name":"Soul","images":[]}""")
                    }
                    HttpMethod.Put -> {
                        assertEquals("/v1/playlists/owned1/images", request.url.encodedPath)
                        assertEquals(ContentType.Image.JPEG, body.contentType.withoutParameters())
                        assertEquals("AQID", body.text)
                        respond("")
                    }
                    else -> error("Unexpected request")
                }
            }
        )
        val client = transport.spotifyWebClient { "demo" }
        try {
            val api = SpotifyLibraryApi(client)
            val playlist = api.createPrivatePlaylist("Soul")
            api.uploadPlaylistCover(playlist.id, byteArrayOf(1, 2, 3))
            assertEquals(listOf(HttpMethod.Post, HttpMethod.Put), methods)
        } finally {
            client.close()
            transport.close()
        }
    }
}
