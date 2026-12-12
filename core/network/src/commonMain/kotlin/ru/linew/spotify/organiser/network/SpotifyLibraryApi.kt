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
                    parameter(LIMIT, limit)
                    parameter(OFFSET, offset)
                }
            }

        checkResponse(response)
        return Json.parseToJsonElement(response.bodyAsText()).jsonObject
    }

    suspend fun accountId(): String {
        val profile = get(PROFILE)
        return listOf(ACCOUNT_ID, ID).firstNotNullOf {
            profile[it]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank)
        }
    }

    suspend fun ownedPlaylists(): List<SavedPlaylist> {
        val ownerId =
            requireNotNull(
                get(PROFILE)[ID]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank)
            )

        val result = mutableMapOf<String, SavedPlaylist>()
        var offset = 0

        while (true) {
            val page = get(OWN_PLAYLISTS, offset)
            for (item in page.getValue(ITEMS).jsonArray) {
                ownedPlaylist(item, ownerId)?.let { result[it.id] = it }
            }
            offset = nextOffset(page, offset) ?: break
        }

        return result.values.toList()
    }

    private fun ownedPlaylist(item: JsonElement, ownerId: String): SavedPlaylist? {
        val data = item as? JsonObject
        val owner = data?.get(OWNER) as? JsonObject
        val id = data?.get(ID)?.jsonPrimitive?.contentOrNull
        val name = data?.get(NAME)?.jsonPrimitive?.contentOrNull
        if (
            owner?.get(ID)?.jsonPrimitive?.contentOrNull != ownerId ||
            id.isNullOrBlank() ||
            name == null
        ) {
            return null
        }

        return SavedPlaylist(
            id,
            name,
            owner[DISPLAY_NAME]?.jsonPrimitive?.contentOrNull ?: ownerId,
            coverUrl(data?.get(IMAGES)),
        )
    }

    suspend fun createPrivatePlaylist(name: String): SavedPlaylist {
        val response =
            client.post(OWN_PLAYLISTS) {
                contentType(ContentType.Application.Json)
                setBody(
                    buildJsonObject {
                        put(NAME, name)
                        put(PUBLIC, false)
                    }
                        .toString()
                )
            }

        checkResponse(response)
        val body = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val owner = body[OWNER] as? JsonObject

        return SavedPlaylist(
            body.getValue(ID).jsonPrimitive.content,
            body[NAME]?.jsonPrimitive?.contentOrNull ?: name,
            owner?.get(DISPLAY_NAME)?.jsonPrimitive?.contentOrNull,
            coverUrl(body[IMAGES]),
        )
    }

    suspend fun renamePlaylist(id: String, name: String) {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })

        checkResponse(
            client.put(PLAYLIST_PREFIX + id) {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject { put(NAME, name) }.toString())
            }
        )
    }

    suspend fun uploadPlaylistCover(id: String, jpeg: ByteArray) {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() })

        val encoded = Base64.Default.encode(jpeg)
        require(jpeg.isNotEmpty() && encoded.length <= MAX_COVER_BASE64_BYTES)

        checkResponse(
            client.put(PLAYLIST_PREFIX + id + IMAGES_SUFFIX) {
                contentType(ContentType.Image.JPEG)
                setBody(encoded)
            }
        )
    }

    private fun coverUrl(images: JsonElement?): String? =
        (images as? JsonArray).orEmpty().firstNotNullOfOrNull {
            (it as? JsonObject)?.get(URL)?.jsonPrimitive?.contentOrNull?.takeIf { url ->
                url.startsWith(SECURE_URL)
            }
        }

    suspend fun savedTracks(offset: Int): SavedTracksPage {
        val page = get(LIKED_TRACKS, offset)
        val tracks =
            page.getValue(ITEMS).jsonArray.mapNotNull { item ->
                val track =
                    (item as? JsonObject)?.get(TRACK) as? JsonObject ?: return@mapNotNull null
                val id = track[ID]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = track[NAME]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artists =
                    (track[ARTISTS] as? JsonArray).orEmpty().mapNotNull {
                        (it as? JsonObject)?.get(NAME)?.jsonPrimitive?.contentOrNull
                    }
                val cover = coverUrl((track[ALBUM] as? JsonObject)?.get(IMAGES))
                SavedTrack(
                    id,
                    title,
                    artists,
                    track.getValue(DURATION_MS).jsonPrimitive.long,
                    cover,
                    item[ADDED_AT]?.jsonPrimitive?.contentOrNull,
                )
            }

        return SavedTracksPage(
            tracks,
            page.getValue(TOTAL).jsonPrimitive.int,
            nextOffset(page, offset),
        )
    }

    internal companion object {
        private const val LIMIT = "limit"
        private const val OFFSET = "offset"
        private const val ACCOUNT_ID = "account_id"
        private const val ID = "id"
        private const val ITEMS = "items"
        private const val OWNER = "owner"
        private const val NAME = "name"
        private const val DISPLAY_NAME = "display_name"
        private const val IMAGES = "images"
        private const val PUBLIC = "public"
        private const val URL = "url"
        private const val TRACK = "track"
        private const val ARTISTS = "artists"
        private const val ALBUM = "album"
        private const val DURATION_MS = "duration_ms"
        private const val ADDED_AT = "added_at"
        private const val TOTAL = "total"
        private const val PROFILE = "me"
        private const val OWN_PLAYLISTS = "me/playlists"
        private const val LIKED_TRACKS = "me/tracks"
        private const val SECURE_URL = "https://"
        private const val PLAYLIST_PREFIX = "playlists/"
        private const val IMAGES_SUFFIX = "/images"
        private const val NEXT = "next"

        fun nextOffset(page: JsonObject, offset: Int): Int? {
            val url = page[NEXT]?.jsonPrimitive?.contentOrNull ?: return null

            return requireNotNull(Url(url).parameters[OFFSET]?.toIntOrNull()?.takeIf { it > offset })
        }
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
