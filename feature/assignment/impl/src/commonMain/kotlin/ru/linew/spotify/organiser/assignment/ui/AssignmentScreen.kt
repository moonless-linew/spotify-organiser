package ru.linew.spotify.organiser.assignment.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ru.linew.spotify.organiser.assignment.presentation.AssignmentState
import ru.linew.spotify.organiser.assignment.presentation.AssignmentState.Companion.CHOOSE_PLAYLIST_TAG
import ru.linew.spotify.organiser.assignment.presentation.AssignmentState.Companion.EMPTY_QUERY
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.back
import ru.linew.spotify.organiser.strings.cancel
import ru.linew.spotify.organiser.strings.no_matches
import ru.linew.spotify.organiser.strings.no_playlists
import ru.linew.spotify.organiser.strings.pick_playlist
import ru.linew.spotify.organiser.strings.playlist
import ru.linew.spotify.organiser.strings.retry
import ru.linew.spotify.organiser.strings.search_playlists
import ru.linew.spotify.organiser.strings.skip
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.unlike
import ru.linew.spotify.organiser.ui.components.PlaylistArtwork
import ru.linew.spotify.organiser.ui.icons.ChevronIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentScreen(
    state: AssignmentState,
    retry: () -> Unit,
    dismiss: () -> Unit = {},
    assign: (Action) -> Unit
) {
    var picking by rememberSaveable(state.direction.name) { mutableStateOf(false) }
    val back = { if (picking) picking = false else dismiss() }
    Dialog(onDismissRequest = back) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.fillMaxWidth().imePadding().height(380.dp).padding(vertical = 16.dp)) {
                Text(
                    (if (picking) Res.string.pick_playlist else state.direction.title).text(),
                    Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.titleLarge
                )
                AnimatedContent(
                    picking,
                    modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                    transitionSpec = {
                        val sign = if (targetState) 1 else -1
                        slideInHorizontally { sign * it } togetherWith slideOutHorizontally { -sign * it }
                    },
                ) { showPlaylists ->
                    Column(Modifier.fillMaxSize()) {
                        if (showPlaylists) {
                            PlaylistPicker(state, retry, Modifier.weight(1f), assign)
                        } else {
                            ActionChoices(state, { picking = true }, assign)
                        }
                    }
                }
                TextButton(back, Modifier.align(Alignment.End)) {
                    Text((if (picking) Res.string.back else Res.string.cancel).text())
                }
            }
        }
    }
}

@Composable
private fun ActionChoices(state: AssignmentState, pick: () -> Unit, assign: (Action) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
        AssignmentRow(Res.string.skip.text(), state.selected == SkipTrack) { assign(SkipTrack) }
        AssignmentRow(Res.string.unlike.text(), state.selected == RemoveLike) { assign(RemoveLike) }
        AssignmentRow(
            Res.string.playlist.text(),
            state.playlistLabel != null,
            detail = state.playlistLabel?.text(),
            opensPicker = true,
            click = pick
        )
    }
}

@Composable
private fun PlaylistPicker(
    state: AssignmentState,
    retry: () -> Unit,
    modifier: Modifier,
    assign: (Action) -> Unit
) {
    var query by rememberSaveable { mutableStateOf(EMPTY_QUERY) }
    val matches = remember(state.playlists, query) {
        state.playlists.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }

    OutlinedTextField(
        query,
        { query = it },
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        label = { Text(Res.string.search_playlists.text()) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
    )
    LazyColumn(modifier.fillMaxWidth().selectableGroup()) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                state.error?.let {
                    Text(it.text())
                    TextButton(retry) { Text(Res.string.retry.text()) }
                }
                if (!state.loading && state.error == null && matches.isEmpty()) {
                    Text(
                        (if (state.playlists.isEmpty()) Res.string.no_playlists else Res.string.no_matches).text()
                    )
                }
            }
        }
        items(matches, key = { it.action.toString() }) { (action, name, artwork) ->
            val selected = action == state.selected
            Row(
                Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton) { assign(action) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlaylistArtwork(artwork)
                Text(name, Modifier.weight(1f).padding(horizontal = 12.dp))
                RadioButton(selected = selected, onClick = null)
            }
        }
    }
}

@Composable
private fun AssignmentRow(
    label: String,
    selected: Boolean,
    detail: String? = null,
    opensPicker: Boolean = false,
    click: () -> Unit
) {
    val row = if (opensPicker) Modifier.testTag(CHOOSE_PLAYLIST_TAG) else Modifier
    Row(
        row.fillMaxWidth().selectable(
            selected,
            role = if (opensPicker) Role.Button else Role.RadioButton,
            onClick = click
        )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
        }
        if (opensPicker) ChevronIcon()
    }
}
