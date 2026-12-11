package ru.linew.spotify.organiser.network

class LibraryRequestFailed(val status: Int, val retryAfter: Long?) : Exception(
    "Spotify library request failed ($status)"
)
