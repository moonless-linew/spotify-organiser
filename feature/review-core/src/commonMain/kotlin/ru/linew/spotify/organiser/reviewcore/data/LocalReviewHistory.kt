package ru.linew.spotify.organiser.reviewcore.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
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

class LocalReviewHistory(
    private val read: (String) -> String?,
    private val write: (String, String) -> Unit,
) : ReviewHistoryRepository {
    override fun load(account: String): Map<String, ReviewedCard> {
        val raw = read(account) ?: return emptyMap()
        return Json.parseToJsonElement(raw).jsonArray.associate { row ->
            val record = row.jsonObject
            val directions = record["gestures"] as? JsonObject
            val actions = record.getValue("actions").jsonArray.associate {
                val key = it.jsonPrimitive.content
                val action = when {
                    key == "skip" -> SkipTrack
                    key == "unlike" -> RemoveLike
                    key.startsWith("spotify:") -> SpotifyPlaylist(key.removePrefix("spotify:"))
                    key.startsWith("local:") -> LocalPlaylist(key.removePrefix("local:"))
                    else -> error("Unknown review action")
                }
                val name = directions?.get(key)?.jsonPrimitive?.contentOrNull
                action to Direction.entries.firstOrNull { it.name == name }
            }
            record.getValue("id").jsonPrimitive.content to ReviewedCard(
                actions,
                SwipeVector(record.getValue("x").jsonPrimitive.float, record.getValue("y").jsonPrimitive.float)
            )
        }
    }

    override fun save(account: String, decisions: Map<String, ReviewedCard>) {
        write(
            account,
            buildJsonArray {
                for ((id, card) in decisions) addJsonObject {
                    put("id", id)
                    put("x", card.exit.x)
                    put("y", card.exit.y)
                    val gestures = card.gestures.mapKeys { (action, _) ->
                        when (action) {
                            SkipTrack -> "skip"
                            RemoveLike -> "unlike"
                            is LocalPlaylist -> "local:" + action.name
                            is SpotifyPlaylist -> "spotify:" + action.id
                        }
                    }
                    putJsonArray("actions") { gestures.keys.forEach { add(it) } }
                    putJsonObject("gestures") {
                        gestures.forEach { (key, direction) -> direction?.let { put(key, it.name) } }
                    }
                }
            }.toString()
        )
    }
}
