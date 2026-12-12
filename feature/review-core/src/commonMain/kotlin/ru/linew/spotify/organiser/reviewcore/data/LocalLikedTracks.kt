package ru.linew.spotify.organiser.reviewcore.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksCache
import ru.linew.spotify.organiser.reviewcore.domain.Track

class LocalLikedTracks(
    private val read: suspend (String) -> String?,
    private val write: suspend (String, String) -> Unit,
) : LikedTracksCache {
    override suspend fun load(account: String): List<Track>? = withContext(Dispatchers.Default) {
        val raw = read("liked-tracks.v1/$account") ?: return@withContext null
        runCatching {
            Json.decodeFromString<List<Map<String, String>>>(raw).map { row ->
                Track(
                    id = row.getValue("id"),
                    title = row.getValue("title"),
                    artist = row.getValue("artist"),
                    firstArtist = row["firstArtist"] ?: row.getValue("artist").substringBefore(", "),
                    duration = row.getValue("duration"),
                    durationMs = row["durationMs"]?.toLongOrNull(),
                    coverUrl = row["cover"],
                    addedAt = row["addedAt"]?.toLong(),
                )
            }
        }.getOrNull()
    }

    override suspend fun save(account: String, tracks: List<Track>) = withContext(Dispatchers.Default) {
        val rows = tracks.map { track ->
            buildMap {
                put("id", track.id)
                put("title", track.title)
                put("artist", track.artist)
                put("firstArtist", track.firstArtist)
                put("duration", track.duration)
                track.durationMs?.let { put("durationMs", it.toString()) }
                track.coverUrl?.let { put("cover", it) }
                track.addedAt?.let { put("addedAt", it.toString()) }
            }
        }
        write("liked-tracks.v1/$account", Json.encodeToString(rows))
    }
}
