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
import ru.linew.spotify.organiser.common.tryCatching
import ru.linew.spotify.organiser.reviewcore.domain.Binding
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistCatalog
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist

class LocalReviewSettings(
    private val read: () -> String?,
    private val write: (String) -> Unit,
    private val live: Boolean = false,
) : ReviewSettingsRepository {
    override fun load(): ReviewSettings {
        val raw = read() ?: return ReviewSettings.initial()
        return tryCatching { decode(Json.parseToJsonElement(raw).jsonObject) }
            .getOrElse { ReviewSettings.initial() }
    }

    private fun decode(root: JsonObject): ReviewSettings {
        val names = root.getValue(PLAYLISTS).jsonArray.map { it.jsonPrimitive.content }
        val rows = root.getValue(DIRECTIONS).jsonArray
        require(rows.size == Direction.entries.size)

        val legacy = live && root[VERSION] == null
        val defaults = ReviewSettings.initial()
        val bindings = Direction.entries.associateWith { direction ->
            val binding = decodeBinding(rows[direction.ordinal].jsonObject, names)
            if (legacy && binding.action is LocalPlaylist) defaults.bindings.getValue(direction) else binding
        }

        val labels = (root[PLAYLIST_NAMES] as? JsonObject).orEmpty().mapValues { it.value.jsonPrimitive.content }
        return ReviewSettings(bindings, PlaylistCatalog(playlists = names, localPlaylistNames = labels))
    }

    private fun decodeBinding(row: JsonObject, names: List<String>): Binding {
        val action = row[SPOTIFY_ID]?.jsonPrimitive?.content?.let(::SpotifyPlaylist)
            ?: when (val id = row.getValue(ACTION).jsonPrimitive.int) {
                SKIP_ID -> SkipTrack
                REMOVE_LIKE_ID -> RemoveLike
                else -> LocalPlaylist(names[id])
            }

        return Binding(
            action,
            row.getValue(ENABLED).jsonPrimitive.boolean,
            row[AUTO_PLAYLIST]?.jsonPrimitive?.boolean == true,
        )
    }

    override fun save(settings: ReviewSettings) {
        val directions = Direction.entries.map { direction ->
            encodeBinding(settings.bindings.getValue(direction), settings.catalog.playlists)
        }
        val record = buildJsonObject {
            put(VERSION, 2)
            put(PLAYLIST_NAMES, JsonObject(settings.catalog.localPlaylistNames.mapValues { JsonPrimitive(it.value) }))
            put(PLAYLISTS, JsonArray(settings.catalog.playlists.map(::JsonPrimitive)))
            put(DIRECTIONS, JsonArray(directions))
        }

        write(record.toString())
    }

    private fun encodeBinding(binding: Binding, names: List<String>) = buildJsonObject {
        val action = binding.action
        val id = when (action) {
            is SpotifyPlaylist, SkipTrack -> SKIP_ID
            RemoveLike -> REMOVE_LIKE_ID
            is LocalPlaylist -> names.indexOf(action.name)
        }

        put(ENABLED, binding.enabled)
        put(ACTION, id)
        if (binding.autoPlaylist) put(AUTO_PLAYLIST, true)
        if (action is SpotifyPlaylist) put(SPOTIFY_ID, action.id)
    }

    private companion object {
        const val SKIP_ID = -1
        const val REMOVE_LIKE_ID = -2
        const val PLAYLISTS = "playlists"
        const val DIRECTIONS = "directions"
        const val SPOTIFY_ID = "spotifyId"
        const val ACTION = "action"
        const val ENABLED = "enabled"
        const val AUTO_PLAYLIST = "autoPlaylist"
        const val PLAYLIST_NAMES = "playlistNames"
        const val VERSION = "version"
    }
}
