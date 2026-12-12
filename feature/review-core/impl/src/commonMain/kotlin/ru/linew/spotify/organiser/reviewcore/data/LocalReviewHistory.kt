package ru.linew.spotify.organiser.reviewcore.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewHistoryRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
import ru.linew.spotify.organiser.reviewcore.domain.Track

class LocalReviewHistory(
    private val read: (String) -> String?,
    private val write: (String, String) -> Unit,
) : ReviewHistoryRepository {
    private var encoded = emptyMap<String, Pair<ReviewedCard, String>>()

    override fun load(account: String): Map<String, ReviewedCard> {
        encoded = emptyMap()
        val raw = read(account) ?: return emptyMap()

        return Json.parseToJsonElement(raw).jsonArray.associate { row ->
            val record = row.jsonObject
            val directions = record[GESTURES] as? JsonObject
            val actions = record.getValue(ACTIONS).jsonArray.associate {
                val key = it.jsonPrimitive.content
                val action = decodeAction(key)
                val name = directions?.get(key)?.jsonPrimitive?.contentOrNull
                action to Direction.entries.firstOrNull { it.name == name }
            }

            val id = record.getValue(ID).jsonPrimitive.content
            val track = (record[TRACK] as? JsonObject)?.let { decodeTrack(id, it) }

            id to ReviewedCard(
                actions,
                SwipeVector(record.getValue(X).jsonPrimitive.float, record.getValue(Y).jsonPrimitive.float),
                track,
                (record[CHANGES] as? JsonObject).orEmpty().map { (key, value) ->
                    decodeAction(key) to (value.jsonPrimitive.booleanOrNull == true)
                }.toMap(),
                when {
                    record[UNDOING]?.jsonPrimitive?.booleanOrNull == true -> SyncOperation.Undo
                    record[PENDING]?.jsonPrimitive?.booleanOrNull == true -> SyncOperation.Save
                    else -> null
                }
            )
        }
    }

    private fun decodeTrack(id: String, data: JsonObject): Track {
        val artist = data.getValue(ARTIST).jsonPrimitive.content

        return Track(
            title = data.getValue(TITLE).jsonPrimitive.content,
            artist = artist,
            duration = data.getValue(DURATION).jsonPrimitive.content,
            id = id,
            durationMs = data[DURATION_MS]?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
            firstArtist = data[FIRST_ARTIST]?.jsonPrimitive?.contentOrNull
                ?: artist.substringBefore(Track.ARTIST_SEPARATOR),
            genre = data[GENRE]?.jsonPrimitive?.contentOrNull,
            sampleCover = data[SAMPLE_COVER]?.jsonPrimitive?.contentOrNull,
            coverUrl = data[COVER]?.jsonPrimitive?.contentOrNull,
        )
    }

    override fun save(account: String, decisions: Map<String, ReviewedCard>) {
        val rows = decisions.mapValues { (id, card) ->
            encoded[id]?.takeIf { it.first == card } ?: (card to encode(id, card))
        }

        val json = rows.values.joinToString(SEPARATOR, ARRAY_START, ARRAY_END) { it.second }
        write(account, json)
        encoded = rows
    }

    private fun encode(id: String, card: ReviewedCard) = buildJsonObject {
        put(ID, id)
        put(X, card.exit.x)
        put(Y, card.exit.y)

        card.track?.let { track ->
            putJsonObject(TRACK) {
                put(TITLE, track.title)
                put(ARTIST, track.artist)
                put(FIRST_ARTIST, track.firstArtist)
                put(DURATION, track.duration)
                track.durationMs?.let { put(DURATION_MS, it) }
                put(COVER, track.coverUrl)
                put(GENRE, track.genre)
                put(SAMPLE_COVER, track.sampleCover)
            }
        }

        put(PENDING, card.pendingOperation == SyncOperation.Save)
        put(UNDOING, card.undoing)
        putJsonObject(CHANGES) { card.changes.forEach { (action, changed) -> put(key(action), changed) } }

        val gestures = card.gestures.mapKeys { key(it.key) }
        putJsonArray(ACTIONS) { gestures.keys.forEach { add(it) } }
        putJsonObject(GESTURES) {
            gestures.forEach { (key, direction) -> direction?.let { put(key, it.name) } }
        }
    }.toString()

    private fun key(action: ru.linew.spotify.organiser.reviewcore.domain.Action) = when (action) {
        SkipTrack -> SKIP
        RemoveLike -> UNLIKE
        is SpotifyPlaylist -> SPOTIFY_PREFIX + action.id
        is LocalPlaylist -> LOCAL_PREFIX + action.name
    }

    private fun decodeAction(key: String) = when {
        key == SKIP -> SkipTrack
        key == UNLIKE -> RemoveLike
        key.startsWith(SPOTIFY_PREFIX) -> SpotifyPlaylist(key.removePrefix(SPOTIFY_PREFIX))
        key.startsWith(LOCAL_PREFIX) -> LocalPlaylist(key.removePrefix(LOCAL_PREFIX))
        else -> error(UNKNOWN_ACTION)
    }

    private companion object {
        const val GESTURES = "gestures"
        const val ACTIONS = "actions"
        const val ID = "id"
        const val TRACK = "track"
        const val TITLE = "title"
        const val ARTIST = "artist"
        const val DURATION = "duration"
        const val DURATION_MS = "durationMs"
        const val FIRST_ARTIST = "firstArtist"
        const val GENRE = "genre"
        const val SAMPLE_COVER = "sampleCover"
        const val COVER = "cover"
        const val X = "x"
        const val Y = "y"
        const val CHANGES = "changes"
        const val UNDOING = "undoing"
        const val PENDING = "pending"
        const val SKIP = "skip"
        const val UNLIKE = "unlike"
        const val SPOTIFY_PREFIX = "spotify:"
        const val LOCAL_PREFIX = "local:"
        const val UNKNOWN_ACTION = "Unknown review action"
        const val SEPARATOR = ","
        const val ARRAY_START = "["
        const val ARRAY_END = "]"
    }
}
