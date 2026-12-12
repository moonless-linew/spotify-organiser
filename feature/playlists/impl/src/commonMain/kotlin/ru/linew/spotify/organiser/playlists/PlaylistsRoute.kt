package ru.linew.spotify.organiser.playlists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

object PlaylistsRoute : PlaylistsEntry {
    @Composable
    override fun Content(store: ReviewStore) {
        val model = viewModel { PlaylistsViewModel(store) }
        val state by model.state.collectAsStateWithLifecycle()

        PlaylistsScreen(state, model::edit, model::change, model::save, model::refresh)
    }
}
