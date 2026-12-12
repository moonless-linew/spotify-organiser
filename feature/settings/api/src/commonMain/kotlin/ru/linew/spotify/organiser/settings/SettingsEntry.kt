package ru.linew.spotify.organiser.settings

import androidx.compose.runtime.Composable
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

interface SettingsEntry {
    @Composable
    fun Content(store: ReviewStore)
}
