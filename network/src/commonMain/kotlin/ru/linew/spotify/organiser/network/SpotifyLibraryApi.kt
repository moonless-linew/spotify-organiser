package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64

private const val MAX_COVER_BASE64_BYTES = 256 * 1024
internal const val PAGE_SIZE = 50

class SpotifyLibraryApi(private val client: HttpClient) {
    val review = SpotifyReviewApi(client)

    private suspend fun get(path: String, offset: Int? = null, limit: Int = PAGE_SIZE): JsonObject {
        val response =
            client.get(path) {
                if (offset != null) {
                    parameter("limit", limit)
                    parameter("offset", offset)
                }
            }
        checkResponse(response)
        return Json.parseToJsonElement(response.bodyAsText()).jsonObject
    }

    suspend fun accountId(): String {
        val profile = get("me")
        return listOf("account_id", "id").firstNotNullOf {
            profile[it]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank)
        }
    }

    suspend fun ownedPlaylists(): List<SavedPlaylist> {
        val ownerId =
            requireNotNull(
                get("me")["id"]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank)
            )
        val result = mutableMapOf<String, SavedPlaylist>()
        var offset = 0
        while (true) {
            val page = get("me/playlists", offset)
            for (item in page.getValue("items").jsonArray) {
                ownedPlaylist(item, ownerId)?.let { result[it.id] = it }
            }
            offset = nextOffset(page, offset) ?: break
        }
        return result.values.toList()
    }

    private fun ownedPlaylist(item: JsonElement, ownerId: String): SavedPlaylist? {
        val data = item as? JsonObject
        val owner = data?.get("owner") as? JsonObject
        val id = data?.get("id")?.jsonPrimitive?.contentOrNull
        val name = data?.get("name")?.jsonPrimitive?.contentOrNull
        if (
            owner?.get("id")?.jsonPrimitive?.contentOrNull != ownerId ||
            id.isNullOrBlank() ||
            name == null
        ) {
            return null
        }
        return SavedPlaylist(
            id,
            name,
            owner["display_name"]?.jsonPrimitive?.contentOrNull ?: ownerId,
            coverUrl(data?.get("images")),
        )
    }

    suspend fun createPrivatePlaylist(name: String): SavedPlaylist {
        val response =
            client.post("me/playlists") {
                contentType(ContentType.Application.Json)
                setBody(
                    buildJsonObject {
                        put("name", name)
                        put("public", false)
                    }
                        .toString()
                )
            }
        checkResponse(response)
        val body = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val owner = body["owner"] as? JsonObject
        return SavedPlaylist(
            body.getValue("id").jsonPrimitive.content,
            body["name"]?.jsonPrimitive?.contentOrNull ?: name,
            owner?.get("display_name")?.jsonPrimitive?.contentOrNull,
            coverUrl(body["images"]),
        )
    }

    suspend fun renamePlaylist(id: String, name: String) {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })
        checkResponse(
            client.put("playlists/$id") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject { put("name", name) }.toString())
            }
        )
    }

    suspend fun uploadPlaylistCover(id: String, jpeg: ByteArray) {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })
        val encoded = Base64.Default.encode(jpeg)
        require(jpeg.isNotEmpty() && encoded.length <= MAX_COVER_BASE64_BYTES)
        checkResponse(
            client.put("playlists/$id/images") {
                contentType(ContentType.Image.JPEG)
                setBody(encoded)
            }
        )
    }

    private fun coverUrl(images: JsonElement?): String? =
        (images as? JsonArray).orEmpty().firstNotNullOfOrNull {
            (it as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull?.takeIf { url ->
                url.startsWith("https://")
            }
        }

    suspend fun savedTracks(offset: Int): SavedTracksPage {
        val page = get("me/tracks", offset)
        val tracks =
            page.getValue("items").jsonArray.mapNotNull { item ->
                val track =
                    (item as? JsonObject)?.get("track") as? JsonObject ?: return@mapNotNull null
                val id = track["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = track["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artists =
                    (track["artists"] as? JsonArray).orEmpty().mapNotNull {
                        (it as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull
                    }
                val cover = coverUrl((track["album"] as? JsonObject)?.get("images"))
                SavedTrack(
                    id,
                    title,
                    artists,
                    track.getValue("duration_ms").jsonPrimitive.long,
                    cover,
                    item["added_at"]?.jsonPrimitive?.contentOrNull,
                )
            }
        return SavedTracksPage(
            tracks,
            page.getValue("total").jsonPrimitive.int,
            nextOffset(page, offset),
        )
    }
}

internal fun checkResponse(response: HttpResponse) {
    if (!response.status.isSuccess()) {
        throw LibraryRequestFailed(
            response.status.value,
            response.headers[HttpHeaders.RetryAfter]?.toLongOrNull(),
        )
    }
}

internal fun nextOffset(page: JsonObject, offset: Int) =
    page["next"]?.jsonPrimitive?.contentOrNull?.let { url ->
        requireNotNull(Url(url).parameters["offset"]?.toIntOrNull()?.takeIf { it > offset })
    }
