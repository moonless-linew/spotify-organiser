package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage

internal fun ReviewState.mergePage(page: TrackPage, decisions: Map<String, ReviewedCard>): ReviewState {
    val known = tracks.associateBy { it.id }
    val newTracks = page.tracks.distinctBy { it.id }.filterNot { it.id in known }
    val catalog = (known + newTracks.associateBy { it.id })
    val restored = decisions.mapNotNull { (id, card) ->
        (catalog[id] ?: card.track)?.takeUnless { card.pending }
    }
    val pending = decisions.values.singleOrNull { it.pending }?.track?.let { catalog[it.id] ?: it }
    val deck = (
        restored + listOfNotNull(pending) + tracks.drop(history.size) +
            newTracks.shuffled()
        ).distinctBy { it.id }
    return copy(
        tracks = deck,
        history = restored.map { decisions.getValue(it.id) },
        total = if (page.nextOffset == null) deck.size else maxOf(total, page.total, deck.size),
        nextOffset = page.nextOffset,
        writeFailed = writeFailed || decisions.values.any { it.pending || it.undoing }
    )
}
