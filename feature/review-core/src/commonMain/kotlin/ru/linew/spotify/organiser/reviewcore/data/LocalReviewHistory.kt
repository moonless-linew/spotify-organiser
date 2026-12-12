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
            val directions = record["gestures"] as? JsonObject
            val actions = record.getValue("actions").jsonArray.associate {
                val key = it.jsonPrimitive.content
                val action = decodeAction(key)
                val name = directions?.get(key)?.jsonPrimitive?.contentOrNull
                action to Direction.entries.firstOrNull { it.name == name }
            }
            val id = record.getValue("id").jsonPrimitive.content
            val track = (record["track"] as? JsonObject)?.let {
                Track(
                    it.getValue("title").jsonPrimitive.content,
                    it.getValue("artist").jsonPrimitive.content,
                    it.getValue("duration").jsonPrimitive.content,
                    id,
                    durationMs = it["durationMs"]?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
                    firstArtist = it["firstArtist"]?.jsonPrimitive?.contentOrNull
                        ?: it.getValue("artist").jsonPrimitive.content.substringBefore(", "),
                    genre = it["genre"]?.jsonPrimitive?.contentOrNull,
                    sampleCover = it["sampleCover"]?.jsonPrimitive?.contentOrNull,
                    coverUrl = it["cover"]?.jsonPrimitive?.contentOrNull
                )
            }
            id to ReviewedCard(
                actions,
                SwipeVector(record.getValue("x").jsonPrimitive.float, record.getValue("y").jsonPrimitive.float),
                track,
                (record["changes"] as? JsonObject).orEmpty().map { (key, value) ->
                    decodeAction(key) to (value.jsonPrimitive.booleanOrNull == true)
                }.toMap(),
                record["pending"]?.jsonPrimitive?.booleanOrNull == true,
                record["undoing"]?.jsonPrimitive?.booleanOrNull == true
            )
        }
    }

    override fun save(account: String, decisions: Map<String, ReviewedCard>) {
        val rows = decisions.mapValues { (id, card) ->
            encoded[id]?.takeIf { it.first == card } ?: (card to encode(id, card))
        }
        write(account, rows.values.joinToString(separator = ",", prefix = "[", postfix = "]") { it.second })
        encoded = rows
    }

    private fun encode(id: String, card: ReviewedCard) = buildJsonObject {
        put("id", id)
        put("x", card.exit.x)
        put("y", card.exit.y)
        card.track?.let { track ->
            putJsonObject("track") {
                put("title", track.title)
                put("artist", track.artist)
                put("firstArtist", track.firstArtist)
                put("duration", track.duration)
                track.durationMs?.let { put("durationMs", it) }
                put("cover", track.coverUrl)
                put("genre", track.genre)
                put("sampleCover", track.sampleCover)
            }
        }
        put("pending", card.pending)
        put("undoing", card.undoing)
        putJsonObject("changes") { card.changes.forEach { (action, changed) -> put(key(action), changed) } }
        val gestures = card.gestures.mapKeys { key(it.key) }
        putJsonArray("actions") { gestures.keys.forEach { add(it) } }
        putJsonObject("gestures") {
            gestures.forEach { (key, direction) -> direction?.let { put(key, it.name) } }
        }
    }.toString()

    private fun key(action: ru.linew.spotify.organiser.reviewcore.domain.Action) = when (action) {
        SkipTrack -> "skip"
        RemoveLike -> "unlike"
        is SpotifyPlaylist -> "spotify:" + action.id
        is LocalPlaylist -> "local:" + action.name
    }

    private fun decodeAction(key: String) = when {
        key == "skip" -> SkipTrack
        key == "unlike" -> RemoveLike
        key.startsWith("spotify:") -> SpotifyPlaylist(key.removePrefix("spotify:"))
        key.startsWith("local:") -> LocalPlaylist(key.removePrefix("local:"))
        else -> error("Unknown review action")
    }
}
