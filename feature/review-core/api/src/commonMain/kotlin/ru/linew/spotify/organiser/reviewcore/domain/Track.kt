package ru.linew.spotify.organiser.reviewcore.domain

private const val SECONDS_PER_MINUTE = 60L
private const val MS_PER_SECOND = 1000L
private const val PLAYBACK_DIVISOR = 4L

data class Track(
    val title: String,
    val artist: String,
    val duration: String,
    val id: String,
    val genre: String? = null,
    val coverUrl: String? = null,
    val sampleCover: String? = null,
    val addedAt: Long? = null,
    val firstArtist: String = artist.substringBefore(ARTIST_SEPARATOR),
    val durationMs: Long? = null,
) {
    val hasSpotifyLink get() = id.isNotEmpty() && id.all(Char::isLetterOrDigit)
    val spotifyUrl get() = TRACK_URL + id

    val playbackStartMs: Long get() {
        val seconds = duration.substringAfter(':').toLongOrNull() ?: 0L
        val minutes = duration.substringBefore(':').toLongOrNull() ?: 0L
        val length = durationMs ?: ((minutes * SECONDS_PER_MINUTE + seconds) * MS_PER_SECOND)
        return length.coerceAtLeast(0L) / PLAYBACK_DIVISOR
    }

    companion object {
        private const val TRACK_URL = "https://open.spotify.com/track/"
        const val ARTIST_SEPARATOR = ", "
    }
}
