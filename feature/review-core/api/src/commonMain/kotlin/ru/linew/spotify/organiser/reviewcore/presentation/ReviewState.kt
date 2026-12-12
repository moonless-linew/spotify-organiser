package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Binding
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistCatalog
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.UiText

data class ReviewState(
    val deck: CardDeck = CardDeck(),
    val library: LibraryLoad = LibraryLoad(),
    val playlists: ReviewPlaylists = ReviewPlaylists(),
    val gestures: ReviewGestures = ReviewGestures(),
    val sync: SyncState = SyncState.Idle,
) {
    val settings = ReviewSettings(gestures.bindings, playlists.catalog)
    val canResetHistory get() = deck.history.isNotEmpty() && !library.importing && sync == SyncState.Idle
    val acceptsSwipes get() =
        sync == SyncState.Idle || (sync is SyncState.Writing && sync.operation == SyncOperation.Save)

    val track get() = if (library.importing) null else deck.current

    fun withSettings(settings: ReviewSettings) = copy(
        playlists = playlists.copy(catalog = settings.catalog),
        gestures = gestures.copy(bindings = settings.bindings),
    )
}

data class CardDeck(
    val tracks: List<Track> = emptyList(),
    val history: List<ReviewedCard> = emptyList(),
    val total: Int = tracks.size,
) {
    val current get() = tracks.getOrNull(history.size)

    fun restart(shuffle: Boolean) = copy(tracks = if (shuffle) tracks.shuffled() else tracks, history = emptyList())
}

data class LibraryLoad(
    val nextOffset: Int? = null,
    val refreshOffset: Int? = null,
    val error: UiText? = null,
) {
    val importing get() = nextOffset != null
    val requestedOffset get() = (nextOffset ?: refreshOffset)?.takeIf { error == null }

    fun retry() = if (refreshOffset != null) copy(error = null) else LibraryLoad(nextOffset = nextOffset ?: 0)
}

data class ReviewPlaylists(
    val catalog: PlaylistCatalog = PlaylistCatalog(),
    val status: PlaylistLoad = PlaylistLoad.Idle,
) {
    val loading get() = status == PlaylistLoad.Loading
    val error get() = (status as? PlaylistLoad.Failed)?.message
}

sealed interface PlaylistLoad {
    data object Idle : PlaylistLoad
    data object Loading : PlaylistLoad
    data class Failed(val message: UiText) : PlaylistLoad
}

data class ReviewGestures(
    val bindings: Map<Direction, Binding> = ReviewSettings.initial().bindings,
    val selection: Map<Action, Direction>? = null,
) {
    val draft get() = selection?.keys

    fun update(direction: Direction, binding: Binding) =
        ReviewGestures(bindings + (direction to binding.copy(autoPlaylist = false)))
}

sealed interface SyncState {
    data object Idle : SyncState
    data class Writing(val operation: SyncOperation) : SyncState
    data class Failed(val operation: SyncOperation) : SyncState

    // A later swipe failed to persist while an earlier Spotify request was still running.
    data object FinishingAfterFailure : SyncState
}
