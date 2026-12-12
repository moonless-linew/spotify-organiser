package ru.linew.spotify.organiser.network

data class ConnectTrack(val id: String, val playing: Boolean, val deviceId: String?, val originalId: String? = null) {
    fun matches(trackId: String) = id == trackId || originalId == trackId
}
