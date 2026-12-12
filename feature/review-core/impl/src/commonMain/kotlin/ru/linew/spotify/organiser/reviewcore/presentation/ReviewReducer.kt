package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Binding
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector

internal object ReviewReducer {
    fun reduce(state: ReviewState, intent: ReviewIntent, shuffleOnRestart: Boolean): ReviewState = with(state) {
        when (intent) {
            RetryReviewWrite -> this
            RetryLibrary -> retryImport()
            HoldCard -> beginSelection()
            CancelSelection -> copy(selectedGestures = null)
            ApplySelection -> commit(selectedGestures.orEmpty())
            UndoReview ->
                copy(history = history.dropLast(1), selectedGestures = null)
            RestartReview ->
                copy(
                    history = emptyList(),
                    selectedGestures = null,
                    tracks = restartedTracks(shuffleOnRestart),
                )
            is SwipeCard -> swipe(intent)
            is ToggleGesture -> {
                val binding = settings.bindings.getValue(intent.direction)
                withBinding(intent.direction, binding.copy(enabled = !binding.enabled))
            }
            is AssignGesture -> {
                if (!settings.available(intent.action)) return this
                withBinding(
                    intent.direction,
                    settings.bindings.getValue(intent.direction).copy(action = intent.action),
                )
            }
            is CreateLocalPlaylist -> createLocalPlaylist(intent.name.trim())
        }
    }

    private fun ReviewState.restartedTracks(shuffle: Boolean) = if (shuffle) tracks.shuffled() else tracks

    private fun ReviewState.beginSelection(): ReviewState {
        val enabled = settings.bindings.values.any { it.enabled && settings.available(it.action) }
        return if (track != null && enabled) {
            copy(selectedGestures = selectedGestures.orEmpty())
        } else {
            this
        }
    }

    private fun ReviewState.createLocalPlaylist(name: String): ReviewState {
        val duplicate = settings.playlistActions.any { settings.playlistName(it).equals(name, true) }
        if (name.isEmpty() || name.length > MAX_PLAYLIST_NAME_LENGTH || duplicate) return this

        val id = generateSequence(name) { it + '#' }.first { it !in settings.playlists }
        val names = if (id == name) settings.localPlaylistNames else settings.localPlaylistNames + (id to name)
        return copy(settings = settings.copy(playlists = settings.playlists + id, localPlaylistNames = names))
    }

    private fun ReviewState.swipe(intent: SwipeCard): ReviewState {
        val binding = settings.bindings.getValue(intent.direction)
        if (!binding.enabled || !settings.available(binding.action) || track == null) return this

        val draft = selectedGestures
        val action = binding.action
        return when {
            draft == null -> commit(mapOf(action to intent.direction), intent.exit)
            action == SkipTrack -> commit(draft, intent.exit)
            action in draft -> copy(selectedGestures = draft - action)
            else -> copy(selectedGestures = draft + (action to intent.direction))
        }
    }

    private fun ReviewState.withBinding(direction: Direction, binding: Binding) =
        copy(
            settings = settings.copy(bindings = settings.bindings + (direction to binding.copy(autoPlaylist = false))),
            selectedGestures = null,
        )

    private fun ReviewState.commit(
        actions: Map<Action, Direction>,
        exit: SwipeVector = SwipeVector.up,
    ) =
        if (actions.isEmpty() || track == null) {
            this
        } else {
            copy(history = history + ReviewedCard(actions, exit), selectedGestures = null)
        }

    private fun ReviewState.retryImport() = if (refreshOffset != null) {
        copy(loadError = null)
    } else {
        copy(loadError = null, nextOffset = nextOffset ?: 0)
    }

    fun accepts(state: ReviewState, intent: ReviewIntent): Boolean = when (intent) {
        is AssignGesture, is ToggleGesture, is CreateLocalPlaylist, CancelSelection -> true
        RetryLibrary -> state.acceptsSwipes
        UndoReview, RestartReview -> state.nextOffset == null && state.sync == SyncState.Idle
        HoldCard, ApplySelection, is SwipeCard -> state.nextOffset == null && state.acceptsSwipes
        RetryReviewWrite -> state.sync is SyncState.Failed
    }
}
