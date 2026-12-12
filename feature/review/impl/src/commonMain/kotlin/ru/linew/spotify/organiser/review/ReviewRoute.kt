package ru.linew.spotify.organiser.review

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.completion.CompletionEntry
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.ui.components.safeHorizontalPadding

object ReviewRoute : ReviewEntry {
    @Composable
    override fun Content(store: ReviewStore, player: TrackPlayer?, completion: CompletionEntry) {
        val model = viewModel { ReviewViewModel(store, player) }
        val state by model.state.collectAsStateWithLifecycle()
        val owner = LocalLifecycleOwner.current

        if (state.deck.track != null && state.playback.available) {
            LaunchedEffect(owner, model) {
                owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { model.observePlayback() }
            }
        }

        Box(Modifier.fillMaxSize().safeHorizontalPadding()) {
            ReviewScreen(
                state,
                model::dispatch,
                model::setPlaying,
                model::dismissPlaybackError,
            ) { animateUndo ->
                completion.Content(store, animateUndo)
            }
        }
    }
}
