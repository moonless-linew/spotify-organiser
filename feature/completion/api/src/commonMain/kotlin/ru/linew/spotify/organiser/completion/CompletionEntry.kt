package ru.linew.spotify.organiser.completion

import androidx.compose.runtime.Composable
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

interface CompletionEntry {
    @Composable
    fun Content(store: ReviewStore, animateUndo: (() -> Unit) -> Unit)
}
