package ru.linew.spotify.organiser.playlists.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.playlists.PlaylistsEntry
import ru.linew.spotify.organiser.playlists.presentation.PlaylistsEvent
import ru.linew.spotify.organiser.playlists.presentation.PlaylistsViewModel
import ru.linew.spotify.organiser.reviewcore.presentation.PlaylistStore

object PlaylistsRoute : PlaylistsEntry {
    @Composable
    override fun Content(store: PlaylistStore) {
        val model = viewModel { PlaylistsViewModel(store) }
        val state by model.state.collectAsStateWithLifecycle()

        PlaylistsScreen(
            state,
            { model.onEvent(PlaylistsEvent.Edit(it)) },
            { model.onEvent(PlaylistsEvent.Change(it)) },
            { model.onEvent(PlaylistsEvent.Save) },
            { model.onEvent(PlaylistsEvent.Refresh) },
        )
    }
}
