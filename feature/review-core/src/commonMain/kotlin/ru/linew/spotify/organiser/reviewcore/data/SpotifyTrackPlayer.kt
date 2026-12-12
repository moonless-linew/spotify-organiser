package ru.linew.spotify.organiser.reviewcore.data

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import ru.linew.spotify.organiser.network.LibraryRequestFailed
import ru.linew.spotify.organiser.network.SpotifyPlaybackApi
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackConfirmed
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackFailure
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackResult
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackStatus
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackUnconfirmed
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.playback_consent
import ru.linew.spotify.organiser.strings.playback_device
import ru.linew.spotify.organiser.strings.playback_failed
import ru.linew.spotify.organiser.strings.playback_restricted
import ru.linew.spotify.organiser.strings.rate_limit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val CONFIRM_READS = 4
private const val SETTLE_MILLIS = 350L
private val READ_ERROR_DELAY = 30.seconds

class SpotifyTrackPlayer(
    private val api: SpotifyPlaybackApi,
    private val permitsPlayback: () -> Boolean,
) : TrackPlayer {
    override suspend fun status(): PlaybackStatus {
        if (!permitsPlayback()) return PlaybackStatus(null, Duration.INFINITE)
        return try {
            val current = api.current()?.takeIf { it.playing }
            PlaybackStatus(current?.id, originalId = current?.originalId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: LibraryRequestFailed) {
            val backoff = (failure.retryAfter?.seconds ?: READ_ERROR_DELAY).coerceAtLeast(READ_ERROR_DELAY)
            PlaybackStatus(null, backoff, confirmed = false)
        } catch (_: Exception) {
            PlaybackStatus(null, READ_ERROR_DELAY, confirmed = false)
        }
    }

    override suspend fun setPlaying(track: Track, playing: Boolean): PlaybackResult {
        if (!permitsPlayback()) return PlaybackFailure(ResourceText(Res.string.playback_consent))
        return try {
            if (updatePlayback(track, playing)) PlaybackConfirmed else PlaybackUnconfirmed
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: LibraryRequestFailed) {
            val message = when (failure.status) {
                HttpStatusCode.Forbidden.value -> Res.string.playback_restricted
                HttpStatusCode.NotFound.value -> Res.string.playback_device
                HttpStatusCode.TooManyRequests.value -> Res.string.rate_limit
                else -> Res.string.playback_failed
            }
            PlaybackFailure(ResourceText(message))
        } catch (_: Exception) {
            PlaybackFailure(ResourceText(Res.string.playback_failed))
        }
    }

    private suspend fun updatePlayback(track: Track, playing: Boolean): Boolean {
        var current = api.current()
        if (!playing && current?.matches(track.id) != true) {
            delay(SETTLE_MILLIS)
            current = api.current()
        }
        if (current?.matches(track.id) == true) {
            if (current.playing != playing) {
                if (playing) api.resume(current.deviceId) else api.pause(current.deviceId)
            }
        } else if (playing) {
            api.play(track.id, track.playbackStartMs)
        }
        return awaitPlayerState(track.id, playing)
    }

    private suspend fun awaitPlayerState(trackId: String, playing: Boolean): Boolean {
        repeat(CONFIRM_READS) { attempt ->
            delay(SETTLE_MILLIS * (attempt + 1))
            val current = api.current()
            val reached = if (playing) {
                current?.matches(trackId) == true && current.playing
            } else {
                current?.playing != true
            }
            if (reached) return true
        }
        return false
    }
}
