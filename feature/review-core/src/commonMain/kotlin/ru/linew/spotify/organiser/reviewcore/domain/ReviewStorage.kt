package ru.linew.spotify.organiser.reviewcore.domain

class ReviewStorage(val history: ReviewHistoryRepository, val library: LikedTracksCache? = null)
