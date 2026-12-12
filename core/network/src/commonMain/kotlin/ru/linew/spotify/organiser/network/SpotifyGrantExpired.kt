package ru.linew.spotify.organiser.network

class SpotifyGrantExpired : Exception(REJECTED_GRANT) {
    private companion object {
        const val REJECTED_GRANT = "Spotify rejected the authorization grant"
    }
}
