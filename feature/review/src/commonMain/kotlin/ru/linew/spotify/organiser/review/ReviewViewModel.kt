package ru.linew.spotify.organiser.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackConfirmed
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackFailure
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewIntent
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

class ReviewViewModel(private val store: ReviewStore, private val player: TrackPlayer? = null) : ViewModel() {
    val state = store.state
    private val currentPlayback = MutableStateFlow(PlaybackState(available = player != null))
    val playback = currentPlayback.asStateFlow()

    private var playbackRevision = 0L

    suspend fun observePlayback() {
        val source = player ?: return
        while (true) {
            val revision = playbackRevision
            val status = source.status()
            if (status.confirmed && revision == playbackRevision && currentPlayback.value.pendingId == null) {
                val cardId = state.value.track?.id
                val playingId = if (cardId != null && cardId == status.originalId) cardId else status.playingId
                currentPlayback.value = currentPlayback.value.copy(playingId = playingId)
            }
            delay(status.refreshAfter)
        }
    }

    fun setPlaying(track: Track, playing: Boolean) {
        val source = player ?: return
        if (currentPlayback.value.pendingId != null || state.value.track?.id != track.id) return
        playbackRevision++
        currentPlayback.value = currentPlayback.value.copy(pendingId = track.id, error = null)
        viewModelScope.launch {
            try {
                val result = source.setPlaying(track, playing)
                val previous = currentPlayback.value
                currentPlayback.value = previous.copy(
                    playingId = if (result == PlaybackConfirmed) track.id.takeIf { playing } else previous.playingId,
                    error = (result as? PlaybackFailure)?.message?.takeIf { state.value.track?.id == track.id }
                )
            } finally {
                playbackRevision++
                currentPlayback.value = currentPlayback.value.copy(pendingId = null)
            }
        }
    }

    fun dismissPlaybackError() {
        currentPlayback.value = currentPlayback.value.copy(error = null)
    }

    init {
        viewModelScope.launch {
            state.map { it.requestedOffset }.distinctUntilChanged().collect { offset ->
                if (offset != null) store.loadPage(offset)
            }
        }
        viewModelScope.launch { store.loadPlaylists() }
    }

    fun dispatch(intent: ReviewIntent) { viewModelScope.launch { store.perform(intent) } }
}
