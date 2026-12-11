package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage

internal fun ReviewState.mergePage(page: TrackPage, decisions: Map<String, ReviewedCard>): ReviewState {
    val imported = (tracks + page.tracks).distinctBy { it.id }
    if (page.nextOffset != null) {
        return copy(tracks = imported, total = page.total, nextOffset = page.nextOffset)
    }
    val catalog = imported.associateBy { it.id }
    val reviewed = decisions.mapNotNull { (id, card) -> catalog[id] ?: card.track }
    val remaining = imported.filterNot { it.id in decisions }.shuffled()
    val deck = reviewed + remaining
    val history = reviewed.map { decisions.getValue(it.id) }
    val undoing = history.lastOrNull()?.undoing == true
    return copy(
        tracks = deck,
        history = if (undoing) history.dropLast(1) else history,
        total = deck.size,
        nextOffset = null,
        undoing = undoing,
        writeFailed = decisions.values.any { it.pending || it.undoing },
    )
}
