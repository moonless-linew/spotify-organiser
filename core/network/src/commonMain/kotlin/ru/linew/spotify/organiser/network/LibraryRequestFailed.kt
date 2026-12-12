package ru.linew.spotify.organiser.network

class LibraryRequestFailed(val status: Int, val retryAfter: Long?) : Exception(
    REQUEST_FAILED + status + ')'
) {
    private companion object {
        const val REQUEST_FAILED = "Spotify library request failed ("
    }
}
