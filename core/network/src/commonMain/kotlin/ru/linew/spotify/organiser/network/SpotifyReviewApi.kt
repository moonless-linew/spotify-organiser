package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class SpotifyReviewApi(private val client: HttpClient) {
    suspend fun setLiked(trackId: String, liked: Boolean) {
        val uri = trackUri(trackId)
        val response = if (liked) {
            client.put(LIBRARY) { parameter(URIS, uri) }
        } else {
            client.delete(LIBRARY) { parameter(URIS, uri) }
        }
        checkResponse(response)
    }

    suspend fun playlistOccurrences(id: String, trackId: String): Int {
        val uri = trackUri(trackId)
        var offset = 0
        var count = 0
        do {
            val response = client.get(playlistItems(id)) {
                parameter(LIMIT, PAGE_SIZE)
                parameter(OFFSET, offset)
                parameter(FIELDS, MEMBERSHIP_FIELDS)
            }
            checkResponse(response)
            val page = Json.parseToJsonElement(response.bodyAsText()).jsonObject
            count += page.getValue(ITEMS).jsonArray.count { row ->
                val item = (row as? JsonObject)?.get(ITEM) as? JsonObject
                item?.get(URI)?.jsonPrimitive?.contentOrNull == uri
            }
            offset = SpotifyLibraryApi.nextOffset(page, offset) ?: return count
        } while (count < 2)
        return count
    }

    suspend fun setPlaylistTrack(id: String, trackId: String, add: Boolean) {
        val uri = trackUri(trackId)
        val response = if (add) {
            client.post(playlistItems(id)) {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject { putJsonArray(URIS) { add(uri) } }.toString())
            }
        } else {
            client.delete(playlistItems(id)) {
                contentType(ContentType.Application.Json)
                setBody(
                    buildJsonObject {
                        putJsonArray(ITEMS) { add(buildJsonObject { put(URI, uri) }) }
                    }.toString()
                )
            }
        }
        checkResponse(response)
    }

    private fun trackUri(id: String): String {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })
        return TRACK_PREFIX + id
    }

    private fun playlistItems(id: String): String {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })
        return PLAYLIST_PREFIX + id + ITEMS_SUFFIX
    }

    private companion object {
        const val URIS = "uris"
        const val LIMIT = "limit"
        const val OFFSET = "offset"
        const val FIELDS = "fields"
        const val ITEMS = "items"
        const val ITEM = "item"
        const val URI = "uri"
        const val LIBRARY = "me/library"
        const val MEMBERSHIP_FIELDS = "next,items(item(uri))"
        const val TRACK_PREFIX = "spotify:track:"
        const val PLAYLIST_PREFIX = "playlists/"
        const val ITEMS_SUFFIX = "/items"
    }
}
