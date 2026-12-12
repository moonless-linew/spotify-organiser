package ru.linew.spotify.organiser.reviewcore.domain

data class TrackPage(val tracks: List<Track>, val total: Int, val nextOffset: Int?)
