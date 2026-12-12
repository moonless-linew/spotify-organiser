package ru.linew.spotify.organiser.review

import androidx.compose.runtime.Composable
import ru.linew.spotify.organiser.completion.CompletionEntry
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.LibraryStore

interface ReviewEntry {
    @Composable
    fun Content(store: LibraryStore, player: TrackPlayer?, completion: CompletionEntry)
}
