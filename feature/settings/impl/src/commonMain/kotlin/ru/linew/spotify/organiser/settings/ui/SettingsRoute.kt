package ru.linew.spotify.organiser.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.settings.SettingsEntry
import ru.linew.spotify.organiser.settings.presentation.SettingsEvent
import ru.linew.spotify.organiser.settings.presentation.SettingsViewModel

object SettingsRoute : SettingsEntry {
    @Composable
    override fun Content(store: ReviewStore) {
        val model = viewModel { SettingsViewModel(store) }
        val state by model.state.collectAsStateWithLifecycle()

        SettingsScreen(state) { model.onEvent(SettingsEvent.Reset) }
    }
}
