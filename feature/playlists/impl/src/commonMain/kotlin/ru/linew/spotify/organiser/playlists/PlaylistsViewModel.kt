package ru.linew.spotify.organiser.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.common.combineState
import ru.linew.spotify.organiser.common.mapState
import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.created_cover_error
import ru.linew.spotify.organiser.strings.save_error

internal class PlaylistsViewModel(private val store: ReviewStore) : ViewModel() {
    private val _editor = MutableStateFlow<PlaylistEditor?>(null)
    val state = store.state.mapState(viewModelScope, PlaylistsUiMapper::from)
        .combineState(_editor, viewModelScope) { playlists, editor -> playlists.copy(editor = editor) }

    init {
        viewModelScope.launch { store.loadPlaylists() }
    }

    fun refresh() {
        viewModelScope.launch { store.loadPlaylists(refresh = true) }
    }

    fun edit(action: Action?) {
        val name = store.state.value.settings.playlistName(action).orEmpty()
        _editor.value = PlaylistEditor(target = action, name = name)
    }

    fun change(value: PlaylistEditor?) {
        if (_editor.value?.saving == false) _editor.value = value
    }

    fun save() {
        val draft = _editor.value ?: return
        if (draft.saving) return

        _editor.value = draft.copy(saving = true, error = null)
        viewModelScope.launch {
            var target = draft.target

            runCatchingCancellable {
                val playlist = target ?: store.createPlaylist(draft.name)
                target = playlist
                store.editPlaylist(playlist, draft.name, draft.cover)
                _editor.value = null
            }.onFailure {
                val message =
                    if (draft.target == null && target != null) {
                        Res.string.created_cover_error
                    } else {
                        Res.string.save_error
                    }
                _editor.value = draft.copy(target = target, error = message)
            }
        }
    }
}
