package ru.linew.spotify.organiser.review

import androidx.compose.runtime.Composable
import ru.linew.spotify.organiser.completion.CompletionEntry
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

interface ReviewEntry {
    @Composable
    fun Content(store: ReviewStore, player: TrackPlayer?, completion: CompletionEntry)
}
