package ru.linew.spotify.organiser.reviewcore.data

import ru.linew.spotify.organiser.network.LibraryRequestFailed
import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.reviewcore.domain.LibraryLoadException
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.access_denied
import ru.linew.spotify.organiser.strings.rate_limit
import ru.linew.spotify.organiser.strings.retry_seconds
import ru.linew.spotify.organiser.strings.spotify_error

private const val FORBIDDEN = 403
private const val TOO_MANY_REQUESTS = 429
private const val MILLIS_PER_SECOND = 1000
private const val SECONDS_PER_MINUTE = 60

class SpotifyLikedTracks(private val api: SpotifyLibraryApi) : LikedTracksRepository {
    override suspend fun load(offset: Int): TrackPage {
        val page =
            try {
                api.savedTracks(offset)
            } catch (e: LibraryRequestFailed) {
                throw LibraryLoadException(
                    when (e.status) {
                        FORBIDDEN -> ResourceText(Res.string.access_denied)
                        TOO_MANY_REQUESTS ->
                            e.retryAfter?.let {
                                ResourceText(Res.string.retry_seconds, it.toString())
                            } ?: ResourceText(Res.string.rate_limit)
                        else -> ResourceText(Res.string.spotify_error, e.status.toString())
                    },
                    e,
                )
            }
        return TrackPage(
            page.tracks.map { track ->
                val seconds = track.durationMs / MILLIS_PER_SECOND
                val duration =
                    "${seconds / SECONDS_PER_MINUTE}:${(seconds % SECONDS_PER_MINUTE).toString().padStart(
                        2,
                        '0',
                    )}"
                Track(
                    track.title,
                    track.artists.joinToString(", "),
                    duration,
                    id = track.id,
                    durationMs = track.durationMs,
                    firstArtist = track.artists.firstOrNull().orEmpty(),
                    coverUrl = track.coverUrl,
                    addedAt = track.addedAt?.let(::addedAtMillis),
                )
            },
            page.total,
            page.nextOffset,
        )
    }
}

@OptIn(kotlin.time.ExperimentalTime::class)
private fun addedAtMillis(value: String): Long? =
    runCatching { kotlin.time.Instant.parse(value).toEpochMilliseconds() }.getOrNull()
