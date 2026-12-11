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
            client.put("me/library") { parameter("uris", uri) }
        } else {
            client.delete("me/library") { parameter("uris", uri) }
        }
        checkResponse(response)
    }

    suspend fun playlistOccurrences(id: String, trackId: String): Int {
        val uri = trackUri(trackId)
        var offset = 0
        var count = 0
        do {
            val response = client.get(playlistItems(id)) {
                parameter("limit", PAGE_SIZE)
                parameter("offset", offset)
                parameter("fields", "next,items(item(uri))")
            }
            checkResponse(response)
            val page = Json.parseToJsonElement(response.bodyAsText()).jsonObject
            count += page.getValue("items").jsonArray.count { row ->
                val item = (row as? JsonObject)?.get("item") as? JsonObject
                item?.get("uri")?.jsonPrimitive?.contentOrNull == uri
            }
            offset = nextOffset(page, offset) ?: return count
        } while (count < 2)
        return count
    }

    suspend fun setPlaylistTrack(id: String, trackId: String, add: Boolean) {
        val uri = trackUri(trackId)
        val response = if (add) {
            client.post(playlistItems(id)) {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject { putJsonArray("uris") { add(uri) } }.toString())
            }
        } else {
            client.delete(playlistItems(id)) {
                contentType(ContentType.Application.Json)
                setBody(
                    buildJsonObject {
                        putJsonArray("items") { add(buildJsonObject { put("uri", uri) }) }
                    }.toString()
                )
            }
        }
        checkResponse(response)
    }

    private fun trackUri(id: String): String {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })
        return "spotify:track:$id"
    }

    private fun playlistItems(id: String): String {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })
        return "playlists/$id/items"
    }
}
