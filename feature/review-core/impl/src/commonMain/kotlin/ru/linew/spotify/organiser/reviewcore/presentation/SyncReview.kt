package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist

internal class SyncReview(private val writer: ReviewWriter) {
    /** Record intent before issuing a write, so retry can reconcile an ambiguous response. */
    private suspend fun sync(
        initial: ReviewedCard,
        checkpoint: () -> Unit,
        save: (ReviewedCard) -> Unit
    ): ReviewedCard {
        val id = requireNotNull(initial.track).id
        var card = initial

        for (action in card.gestures.keys.sortedBy { it == RemoveLike }) {
            checkpoint()
            if (card.undoing && card.changes[action] != true) continue

            val occurrences = (action as? SpotifyPlaylist)?.let { writer.playlistOccurrences(it.id, id) }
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
        return card.copy(pendingOperation = null)
    }

    private suspend fun updateMembership(
        action: Action,
        id: String,
        undoing: Boolean,
        occurrences: Int?
    ) {
        when (action) {
            RemoveLike -> writer.setLiked(id, undoing)
            is SpotifyPlaylist -> when {
                !undoing && occurrences == 0 -> writer.setPlaylistTrack(action.id, id, true)
                undoing && occurrences == 1 -> writer.setPlaylistTrack(action.id, id, false)
                undoing -> check(occurrences == 0) { DUPLICATE_TRACKS }
            }
            else -> Unit
        }
    }

    suspend fun drainQueue(history: ReviewHistory, checkpoint: () -> Unit) {
        history.flush()

        while (true) {
            val change = history.decisions.values.firstOrNull { it.pendingOperation != null } ?: break
            val id = requireNotNull(change.track).id
            val completed = sync(change, checkpoint) { updated ->
                checkpoint()
                history.stage(id, updated)
                history.flush()
            }

            checkpoint()
            history.stage(id, completed.takeUnless { change.undoing })
            history.flush()
        }
    }

    private companion object {
        const val DUPLICATE_TRACKS = "Playlist contains duplicate copies"
    }
}
