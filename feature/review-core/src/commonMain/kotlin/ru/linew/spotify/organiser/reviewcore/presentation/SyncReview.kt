package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist

/** Record intent before issuing a write, so retry can reconcile an ambiguous response. */
internal suspend fun ReviewWriter.sync(
    initial: ReviewedCard,
    checkpoint: () -> Unit,
    save: (ReviewedCard) -> Unit
): ReviewedCard {
    val id = requireNotNull(initial.track).id
    var card = initial
    for (action in card.gestures.keys.sortedBy { it == RemoveLike }) {
        checkpoint()
        if (card.undoing && card.changes[action] != true) continue
        val occurrences = (action as? SpotifyPlaylist)?.let { playlistOccurrences(it.id, id) }
        checkpoint()
        val changed = card.changes[action] ?: (action == RemoveLike || occurrences == 0)
        if (action !in card.changes) {
            card = card.copy(changes = card.changes + (action to changed))
            save(card)
        }
        if (changed) {
            updateMembership(action, id, card.undoing, occurrences)
        }
        checkpoint()
        if (card.undoing) {
            card = card.copy(changes = card.changes - action)
            save(card)
        }
    }
    return card.copy(pending = false, undoing = false)
}

private suspend fun ReviewWriter.updateMembership(
    action: Action,
    id: String,
    undoing: Boolean,
    occurrences: Int?
) {
    when (action) {
        RemoveLike -> setLiked(id, undoing)
        is SpotifyPlaylist -> when {
            !undoing && occurrences == 0 -> setPlaylistTrack(action.id, id, true)
            undoing && occurrences == 1 -> setPlaylistTrack(action.id, id, false)
            undoing -> check(occurrences == 0) { "Playlist contains duplicate copies" }
        }
        else -> Unit
    }
}

/** New swipes can append decisions while the current Spotify request is suspended. */
internal suspend fun ReviewWriter.drainQueue(
    decisions: MutableMap<String, ReviewedCard>,
    checkpoint: () -> Unit,
    save: () -> Unit,
) {
    // Persist local-only gestures again if the previous save failed.
    if (decisions.values.none { it.needsSync }) save()
    while (true) {
        val change = decisions.values.firstOrNull { it.needsSync } ?: break
        val id = requireNotNull(change.track).id
        val completed = sync(change, checkpoint) { updated ->
            checkpoint()
            decisions[id] = updated
            save()
        }
        checkpoint()
        if (change.undoing) decisions.remove(id) else decisions[id] = completed
        save()
    }
}
