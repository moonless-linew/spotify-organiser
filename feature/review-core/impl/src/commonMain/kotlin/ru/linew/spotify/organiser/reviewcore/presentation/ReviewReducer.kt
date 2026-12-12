package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector

internal object ReviewReducer {
    fun reduce(state: ReviewState, intent: ReviewIntent, shuffleOnRestart: Boolean): ReviewState = with(state) {
        when (intent) {
            RetryReviewWrite -> this
            RetryLibrary -> copy(library = library.retry())
            HoldCard -> beginSelection()
            CancelSelection -> select(null)
            ApplySelection -> commit(gestures.selection.orEmpty())
            UndoReview -> withDeck(deck.copy(history = deck.history.dropLast(1)))
            RestartReview -> withDeck(deck.restart(shuffleOnRestart))
            is SwipeCard -> swipe(intent)
            is ToggleGesture -> {
                val binding = settings.bindings.getValue(intent.direction)
                copy(gestures = gestures.update(intent.direction, binding.copy(enabled = !binding.enabled)))
            }
            is AssignGesture -> {
                if (!settings.catalog.available(intent.action)) return this
                val binding = gestures.bindings.getValue(intent.direction).copy(action = intent.action)
                copy(gestures = gestures.update(intent.direction, binding))
            }
            is CreateLocalPlaylist -> createLocalPlaylist(intent.name.trim())
        }
    }

    private fun ReviewState.withDeck(next: CardDeck) = copy(deck = next, gestures = gestures.copy(selection = null))

    private fun ReviewState.select(actions: Map<Action, Direction>?) = copy(
        gestures = gestures.copy(selection = actions)
    )

    private fun ReviewState.beginSelection(): ReviewState {
        val enabled = settings.bindings.values.any { it.enabled && settings.catalog.available(it.action) }
        return if (track != null && enabled) {
            select(gestures.selection.orEmpty())
        } else {
            this
        }
    }

    private fun ReviewState.createLocalPlaylist(name: String): ReviewState {
        val catalog = playlists.catalog
        val duplicate = catalog.playlistActions.any { catalog.playlistName(it).equals(name, true) }
        if (name.isEmpty() || name.length > MAX_PLAYLIST_NAME_LENGTH || duplicate) return this

        val id = generateSequence(name) { it + '#' }.first { it !in catalog.playlists }
        val names = if (id == name) catalog.localPlaylistNames else catalog.localPlaylistNames + (id to name)
        val updated = catalog.copy(playlists = catalog.playlists + id, localPlaylistNames = names)
        return copy(playlists = playlists.copy(catalog = updated))
    }

    private fun ReviewState.swipe(intent: SwipeCard): ReviewState {
        val binding = settings.bindings.getValue(intent.direction)
        if (!binding.enabled || !settings.catalog.available(binding.action) || track == null) return this

        val draft = gestures.selection
        val action = binding.action
        return when {
            draft == null -> commit(mapOf(action to intent.direction), intent.exit)
            action == SkipTrack -> commit(draft, intent.exit)
            action in draft -> select(draft - action)
            else -> select(draft + (action to intent.direction))
        }
    }

    private fun ReviewState.commit(
        actions: Map<Action, Direction>,
        exit: SwipeVector = SwipeVector.up,
    ) =
        if (actions.isEmpty() || track == null) {
            this
        } else {
            withDeck(deck.copy(history = deck.history + ReviewedCard(actions, exit)))
        }

    fun accepts(state: ReviewState, intent: ReviewIntent): Boolean = when (intent) {
        is AssignGesture, is ToggleGesture, is CreateLocalPlaylist, CancelSelection -> true
        RetryLibrary -> state.acceptsSwipes
        UndoReview, RestartReview -> !state.library.importing && state.sync == SyncState.Idle
        HoldCard, ApplySelection, is SwipeCard -> !state.library.importing && state.acceptsSwipes
        RetryReviewWrite -> state.sync is SyncState.Failed
    }
}
