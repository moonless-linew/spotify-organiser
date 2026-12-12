package ru.linew.spotify.organiser.network

data class SavedTracksPage(val tracks: List<SavedTrack>, val total: Int, val nextOffset: Int?)
