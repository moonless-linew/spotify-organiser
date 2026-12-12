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
        val response = client.get(PLAYER) { header(HttpHeaders.CacheControl, NO_CACHE) }
        checkResponse(response)
        if (response.status == HttpStatusCode.NoContent) return null

        val state = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val item = state[ITEM] as? JsonObject
        val id = item?.get(ID)?.jsonPrimitive?.contentOrNull
        val playing = state[IS_PLAYING]?.jsonPrimitive?.booleanOrNull
        val original = item?.get(LINKED_FROM) as? JsonObject
        val device = state[DEVICE] as? JsonObject

        return if (id != null && playing != null && item[TYPE]?.jsonPrimitive?.contentOrNull == TRACK) {
            ConnectTrack(
                id,
                playing,
                device?.get(ID)?.jsonPrimitive?.contentOrNull,
                original?.get(ID)?.jsonPrimitive?.contentOrNull
            )
        } else {
            null
        }
    }

    suspend fun pause(deviceId: String?) = control(PAUSE, deviceId)

    suspend fun resume(deviceId: String?) = control(PLAY, deviceId)

    private suspend fun control(command: String, deviceId: String?) {
        checkResponse(client.put(PLAYER + '/' + command) { deviceId?.let { parameter(DEVICE_ID, it) } })
    }

    suspend fun play(trackId: String, positionMs: Long) {
        require(trackId.isNotEmpty() && trackId.all(Char::isLetterOrDigit))

        val body = buildJsonObject {
            putJsonArray(URIS) { add(TRACK_PREFIX + trackId) }
            put(POSITION_MS, positionMs)
        }
        checkResponse(
            client.put(START_PLAYBACK) {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
        )
    }

    private companion object {
        const val ITEM = "item"
        const val ID = "id"
        const val IS_PLAYING = "is_playing"
        const val LINKED_FROM = "linked_from"
        const val DEVICE = "device"
        const val TYPE = "type"
        const val TRACK = "track"
        const val PAUSE = "pause"
        const val PLAY = "play"
        const val DEVICE_ID = "device_id"
        const val URIS = "uris"
        const val POSITION_MS = "position_ms"
        const val PLAYER = "me/player"
        const val START_PLAYBACK = "me/player/play"
        const val NO_CACHE = "no-cache"
        const val TRACK_PREFIX = "spotify:track:"
    }
}
