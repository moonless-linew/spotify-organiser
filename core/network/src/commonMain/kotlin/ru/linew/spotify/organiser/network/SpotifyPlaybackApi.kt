package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class SpotifyPlaybackApi(private val client: HttpClient) {
    suspend fun current(): ConnectTrack? {
        val response = client.get("me/player") { header(HttpHeaders.CacheControl, "no-cache") }
        checkResponse(response)
        if (response.status == HttpStatusCode.NoContent) return null
        val state = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val item = state["item"] as? JsonObject
        val id = item?.get("id")?.jsonPrimitive?.contentOrNull
        val playing = state["is_playing"]?.jsonPrimitive?.booleanOrNull
        val original = item?.get("linked_from") as? JsonObject
        val device = state["device"] as? JsonObject
        return if (id != null && playing != null && item["type"]?.jsonPrimitive?.contentOrNull == "track") {
            ConnectTrack(
                id,
                playing,
                device?.get("id")?.jsonPrimitive?.contentOrNull,
                original?.get("id")?.jsonPrimitive?.contentOrNull
            )
        } else {
            null
        }
    }

    suspend fun pause(deviceId: String?) = control("pause", deviceId)

    suspend fun resume(deviceId: String?) = control("play", deviceId)

    private suspend fun control(command: String, deviceId: String?) {
        checkResponse(client.put("me/player/$command") { deviceId?.let { parameter("device_id", it) } })
    }

    suspend fun play(trackId: String, positionMs: Long) {
        require(trackId.isNotEmpty() && trackId.all(Char::isLetterOrDigit))
        val body = buildJsonObject {
            putJsonArray("uris") { add("spotify:track:$trackId") }
            put("position_ms", positionMs)
        }
        checkResponse(
            client.put("me/player/play") {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
        )
    }
}
