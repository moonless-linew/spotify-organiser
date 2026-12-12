package ru.linew.spotify.organiser.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.playlistName
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.created_cover_error
import ru.linew.spotify.organiser.strings.save_error

private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5000L

class PlaylistsViewModel(private val store: ReviewStore) : ViewModel() {
    val state =
        store.state
            .map { it.playlistsState() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
                store.state.value.playlistsState(),
            )

    private val currentEditor = MutableStateFlow<PlaylistEditor?>(null)
    val editor = currentEditor.asStateFlow()

    init {
        viewModelScope.launch { store.loadPlaylists() }
    }

    fun refresh() {
        viewModelScope.launch { store.loadPlaylists(refresh = true) }
    }

    fun edit(action: Action?) {
        val name = store.state.value.settings.playlistName(action).orEmpty()
        currentEditor.value = PlaylistEditor(target = action, name = name)
    }

    fun change(value: PlaylistEditor?) {
        if (currentEditor.value?.saving == false) currentEditor.value = value
    }

    fun save() {
        val draft = currentEditor.value ?: return
        if (draft.saving) return
        currentEditor.value = draft.copy(saving = true, error = null)
        viewModelScope.launch {
            var target = draft.target
            try {
                target = target ?: store.createPlaylist(draft.name)
                store.editPlaylist(target, draft.name, draft.cover)
                currentEditor.value = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val message =
                    if (draft.target == null && target != null) {
                        Res.string.created_cover_error
                    } else {
                        Res.string.save_error
                    }
                currentEditor.value = draft.copy(target = target, error = message)
            }
        }
    }
}
