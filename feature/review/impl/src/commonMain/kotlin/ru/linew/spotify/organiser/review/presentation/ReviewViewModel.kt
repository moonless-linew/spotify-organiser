package ru.linew.spotify.organiser.review.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.combineState
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackConfirmed
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackFailure
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.ApplySelection
import ru.linew.spotify.organiser.reviewcore.presentation.CancelSelection
import ru.linew.spotify.organiser.reviewcore.presentation.HoldCard
import ru.linew.spotify.organiser.reviewcore.presentation.LibraryStore
import ru.linew.spotify.organiser.reviewcore.presentation.RetryLibrary
import ru.linew.spotify.organiser.reviewcore.presentation.RetryReviewWrite
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewIntent
import ru.linew.spotify.organiser.reviewcore.presentation.SwipeCard
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview

internal class ReviewViewModel(private val store: LibraryStore, private val player: TrackPlayer? = null) : ViewModel() {
    private val _playback = MutableStateFlow(PlaybackState(available = player != null))
    val state = store.state.combineState(_playback, viewModelScope, ReviewUiMapper::deck, ::ReviewUiState)

    private var playbackRevision = 0L

    suspend fun observePlayback() {
        val source = player ?: return
        while (true) {
            val revision = playbackRevision
            val status = source.status()
            if (status.confirmed && revision == playbackRevision && _playback.value.pendingId == null) {
                val cardId = store.state.value.track?.id
                val playingId = if (cardId != null && cardId == status.originalId) cardId else status.playingId
                _playback.value = _playback.value.copy(playingId = playingId)
            }
            delay(status.refreshAfter)
        }
    }

    fun onEvent(event: ReviewEvent) {
        when (event) {
            is ReviewEvent.Playback -> setPlaying(event.track, event.playing)
            ReviewEvent.DismissPlaybackError -> _playback.value = _playback.value.copy(error = null)
            is ReviewEvent.Swipe -> dispatch(SwipeCard(event.direction, event.exit))
            ReviewEvent.Hold -> dispatch(HoldCard)
            ReviewEvent.Apply -> dispatch(ApplySelection)
            ReviewEvent.Cancel -> dispatch(CancelSelection)
            ReviewEvent.Undo -> dispatch(UndoReview)
            ReviewEvent.RetryLibrary -> dispatch(RetryLibrary)
            ReviewEvent.RetryWrite -> dispatch(RetryReviewWrite)
        }
    }

    private fun setPlaying(track: Track, playing: Boolean) {
        val source = player ?: return
        if (_playback.value.pendingId != null || store.state.value.track?.id != track.id) return

        playbackRevision++
        _playback.value = _playback.value.copy(pendingId = track.id, error = null)

        viewModelScope.launch {
            try {
                val result = source.setPlaying(track, playing)
                val previous = _playback.value
                _playback.value = previous.copy(
                    playingId = if (result == PlaybackConfirmed) track.id.takeIf { playing } else previous.playingId,
                    error = (result as? PlaybackFailure)?.message?.takeIf { store.state.value.track?.id == track.id }
                )
            } finally {
                playbackRevision++
                _playback.value = _playback.value.copy(pendingId = null)
            }
        }
    }

    init {
        viewModelScope.launch {
            store.state.map { it.library.requestedOffset }.distinctUntilChanged().collect { offset ->
                if (offset != null) store.loadPage(offset)
            }
        }
        viewModelScope.launch { store.loadPlaylists() }
    }

    private fun dispatch(intent: ReviewIntent) { viewModelScope.launch { store.dispatch(intent) } }
}
