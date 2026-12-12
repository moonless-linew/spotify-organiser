package ru.linew.spotify.organiser.reviewcore.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import ru.linew.spotify.organiser.reviewcore.domain.Binding
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist

private const val REMOVE_LIKE_ID = -2

class LocalReviewSettings(
    private val read: () -> String?,
    private val write: (String) -> Unit,
    private val live: Boolean = false,
) : ReviewSettingsRepository {
    override fun load(): ReviewSettings {
        val raw = read() ?: return defaults()
        return runCatching {
            val root = Json.parseToJsonElement(raw).jsonObject
            val names = root.getValue("playlists").jsonArray.map { it.jsonPrimitive.content }
            val rows = root.getValue("directions").jsonArray
            require(rows.size == Direction.entries.size)
            val loaded =
                ReviewSettings(
                    names,
                    Direction.entries.associateWith {
                        val row = rows[it.ordinal].jsonObject
                        val action =
                            row["spotifyId"]?.jsonPrimitive?.content?.let(::SpotifyPlaylist)
                                ?: when (val id = row.getValue("action").jsonPrimitive.int) {
                                    -1 -> SkipTrack
                                    REMOVE_LIKE_ID -> RemoveLike
                                    else -> LocalPlaylist(names[id])
                                }
                        Binding(
                            action,
                            row.getValue("enabled").jsonPrimitive.boolean,
                            row["autoPlaylist"]?.jsonPrimitive?.boolean == true
                        )
                    },
                    localPlaylistNames = (root["playlistNames"] as? JsonObject).orEmpty()
                        .mapValues { it.value.jsonPrimitive.content },
                )
            if (live && root["version"] == null) removeSamples(loaded) else loaded
        }
            .getOrElse { defaults() }
    }

    private fun defaults(): ReviewSettings {
        val sample = ReviewSettings.initial()
        if (!live) return sample
        val settings = removeSamples(sample)
        return settings.copy(
            bindings = settings.bindings.mapValues { (dir, binding) ->
                binding.copy(autoPlaylist = dir == Direction.West || dir == Direction.East)
            }
        )
    }

    private fun removeSamples(settings: ReviewSettings): ReviewSettings {
        val samples = ReviewSettings.initial().playlists
        return settings.copy(
            playlists = settings.playlists - samples.toSet(),
            bindings =
            settings.bindings.mapValues { (_, binding) ->
                if (binding.action is LocalPlaylist && binding.action.name in samples) {
                    Binding(SkipTrack, false)
                } else {
                    binding
                }
            },
        )
    }

    override fun save(settings: ReviewSettings) {
        val directions =
            Direction.entries.map { direction ->
                val binding = settings.bindings.getValue(direction)
                buildJsonObject {
                    put("enabled", binding.enabled)
                    if (binding.autoPlaylist) put("autoPlaylist", true)
                    if (binding.action is SpotifyPlaylist) put("spotifyId", binding.action.id)
                    put(
                        "action",
                        when (val action = binding.action) {
                            is SpotifyPlaylist,
                            SkipTrack -> -1
                            RemoveLike -> REMOVE_LIKE_ID
                            is LocalPlaylist -> settings.playlists.indexOf(action.name)
                        },
                    )
                }
            }
        write(
            JsonObject(
                mapOf(
                    "version" to JsonPrimitive(2),
                    "playlistNames" to JsonObject(settings.localPlaylistNames.mapValues { JsonPrimitive(it.value) }),
                    "playlists" to JsonArray(settings.playlists.map(::JsonPrimitive)),
                    "directions" to JsonArray(directions),
                )
            )
                .toString()
        )
    }
}
