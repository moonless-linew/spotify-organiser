package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksCache
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage

/** Spotify lists saved songs newest first. Read through ties at the previous high-water mark. */
internal class LibraryImport(val cached: List<Track>?) {
    private val newest = cached?.mapNotNull { it.addedAt }?.maxOrNull()
    private val incoming = linkedMapOf<String, Track>()

    fun accept(page: TrackPage): Int? {
        page.tracks.forEach { track -> incoming.getOrPut(track.id) { track } }
        val crossed = newest != null && page.tracks.any { it.addedAt != null && it.addedAt < newest }
        return page.nextOffset.takeUnless { crossed }
    }

    suspend fun persistChanges(account: String?, cache: LikedTracksCache?, reviewed: Collection<ReviewedCard>) {
        if (account == null || cache == null) return
        val previousTracks = reviewed.mapNotNull { it.track }
        val snapshot = (incoming.values + cached.orEmpty() + previousTracks).distinctBy { it.id }
        if (cached != snapshot) cache.save(account, snapshot)
    }

    fun update(state: ReviewState, page: TrackPage, next: Int?, decisions: Map<String, ReviewedCard>): ReviewState =
        when {
            cached == null -> state.mergePage(page, decisions)
            next != null -> state.copy(refreshOffset = next)
            else -> refresh(state)
        }

    private fun refresh(state: ReviewState): ReviewState {
        val known = state.tracks.mapTo(mutableSetOf()) { it.id }
        val additions = incoming.values.filter { it.id !in known }.shuffled()
        val tracks = state.tracks.map { incoming[it.id] ?: it } + additions
        return state.copy(tracks = tracks, total = tracks.size, refreshOffset = null, loadError = null)
    }
}
