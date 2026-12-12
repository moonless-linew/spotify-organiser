package ru.linew.spotify.organiser.reviewcore.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksCache
import ru.linew.spotify.organiser.reviewcore.domain.Track

class LocalLikedTracks(
    private val read: suspend (String) -> String?,
    private val write: suspend (String, String) -> Unit,
) : LikedTracksCache {
    override suspend fun load(account: String): List<Track>? = withContext(Dispatchers.Default) {
        val raw = read(CACHE_PREFIX + account) ?: return@withContext null

        runCatchingCancellable {
            Json.decodeFromString<List<Map<String, String>>>(raw).map { row ->
                Track(
                    id = row.getValue(ID),
                    title = row.getValue(TITLE),
                    artist = row.getValue(ARTIST),
                    firstArtist = row[FIRST_ARTIST] ?: row.getValue(ARTIST).substringBefore(Track.ARTIST_SEPARATOR),
                    duration = row.getValue(DURATION),
                    durationMs = row[DURATION_MS]?.toLongOrNull(),
                    coverUrl = row[COVER],
                    addedAt = row[ADDED_AT]?.toLong(),
                )
            }
        }.getOrNull()
    }

    override suspend fun save(account: String, tracks: List<Track>) = withContext(Dispatchers.Default) {
        val rows = tracks.map { track ->
            buildMap {
                put(ID, track.id)
                put(TITLE, track.title)
                put(ARTIST, track.artist)
                put(FIRST_ARTIST, track.firstArtist)
                put(DURATION, track.duration)
                track.durationMs?.let { put(DURATION_MS, it.toString()) }
                track.coverUrl?.let { put(COVER, it) }
                track.addedAt?.let { put(ADDED_AT, it.toString()) }
            }
        }

        write(CACHE_PREFIX + account, Json.encodeToString(rows))
    }

    private companion object {
        const val ID = "id"
        const val TITLE = "title"
        const val ARTIST = "artist"
        const val FIRST_ARTIST = "firstArtist"
        const val DURATION = "duration"
        const val DURATION_MS = "durationMs"
        const val COVER = "cover"
        const val ADDED_AT = "addedAt"
        const val CACHE_PREFIX = "liked-tracks.v1/"
    }
}
