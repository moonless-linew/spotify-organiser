package ru.linew.spotify.organiser.reviewcore.data

import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.common.tryCatching
import ru.linew.spotify.organiser.network.LibraryRequestFailed
import ru.linew.spotify.organiser.network.SavedTrack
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
        val page = runCatchingCancellable { api.savedTracks(offset) }
            .getOrElse { e ->
                if (e !is LibraryRequestFailed) throw e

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

        return TrackPage(page.tracks.map { it.toTrack() }, page.total, page.nextOffset)
    }

    private fun SavedTrack.toTrack() = Track(
        title = title,
        artist = artists.joinToString(Track.ARTIST_SEPARATOR),
        duration = formatDuration(durationMs),
        id = id,
        durationMs = durationMs,
        firstArtist = artists.firstOrNull().orEmpty(),
        coverUrl = coverUrl,
        addedAt = addedAt?.let(::addedAtMillis),
    )

    private fun formatDuration(durationMs: Long): String {
        val seconds = durationMs / MILLIS_PER_SECOND
        val minutes = seconds / SECONDS_PER_MINUTE
        val remainder = (seconds % SECONDS_PER_MINUTE).toString().padStart(2, '0')

        return minutes.toString() + ':' + remainder
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    private fun addedAtMillis(value: String): Long? =
        tryCatching { kotlin.time.Instant.parse(value).toEpochMilliseconds() }.getOrNull()
}
