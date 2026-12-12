package ru.linew.spotify.organiser.playlists.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.playlists.presentation.PlaylistEditor
import ru.linew.spotify.organiser.playlists.presentation.PlaylistRowState
import ru.linew.spotify.organiser.playlists.presentation.PlaylistsState
import ru.linew.spotify.organiser.playlists.presentation.PlaylistsState.Companion.GESTURE_SEPARATOR
import ru.linew.spotify.organiser.playlists.ui.cover.rememberCoverPicker
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.presentation.MAX_PLAYLIST_NAME_LENGTH
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.added_count
import ru.linew.spotify.organiser.strings.cancel
import ru.linew.spotify.organiser.strings.cover_error
import ru.linew.spotify.organiser.strings.create
import ru.linew.spotify.organiser.strings.duplicate
import ru.linew.spotify.organiser.strings.edit_playlist
import ru.linew.spotify.organiser.strings.gallery
import ru.linew.spotify.organiser.strings.name
import ru.linew.spotify.organiser.strings.new_playlist
import ru.linew.spotify.organiser.strings.no_gesture
import ru.linew.spotify.organiser.strings.no_playlists
import ru.linew.spotify.organiser.strings.save
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.components.PlaylistArtwork
import ru.linew.spotify.organiser.ui.components.safeHorizontalPadding
import ru.linew.spotify.organiser.ui.icons.AddIcon
import ru.linew.spotify.organiser.ui.icons.AddPhotoIcon
import ru.linew.spotify.organiser.ui.icons.GestureSymbols

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    state: PlaylistsState,
    edit: (Action?) -> Unit,
    change: (PlaylistEditor?) -> Unit,
    save: () -> Unit,
    refresh: () -> Unit
) {
    val content: @Composable () -> Unit = {
        PlaylistList(state, edit)
    }
    Box(Modifier.fillMaxSize()) {
        if (state.hasSpotifyCatalog) {
            PullToRefreshBox(state.loading, refresh, Modifier.fillMaxSize()) { content() }
        } else {
            content()
        }
        val createLabel = Res.string.new_playlist.text()
        FloatingActionButton(
            onClick = { edit(null) },
            modifier = Modifier.align(
                Alignment.BottomEnd
            ).safeHorizontalPadding().padding(16.dp).semantics { contentDescription = createLabel },
        ) { AddIcon() }
    }
    state.editor?.let { EditPlaylistDialog(state, it, change, save) }
}

@Composable
private fun PlaylistList(state: PlaylistsState, edit: (Action) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        val direction = LocalLayoutDirection.current
        val width = maxWidth - insets.calculateStartPadding(direction) - insets.calculateEndPadding(direction)
        val columns = (width / 300.dp).toInt().coerceAtLeast(1)
        val rows = state.rows.chunked(columns)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
            item {
                state.error?.let { Text(it.text(), Modifier.safeHorizontalPadding()) }
                if (!state.loading && state.error == null && rows.isEmpty()) {
                    Text(Res.string.no_playlists.text(), Modifier.safeHorizontalPadding())
                }
            }
            items(rows, key = { it.first().playlist.action.toString() }) { row ->
                Column {
                    Row(Modifier.fillMaxWidth().safeHorizontalPadding()) {
                        row.forEach { item ->
                            Box(Modifier.weight(1f)) { PlaylistRow(item) { edit(item.playlist.action) } }
                        }
                        if (row.size < columns) Spacer(Modifier.weight((columns - row.size).toFloat()))
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(row: PlaylistRowState, edit: () -> Unit) {
    val gestures = row.gestures
        .joinToString(GESTURE_SEPARATOR) { GestureSymbols.symbol(it.ordinal) }.ifEmpty { Res.string.no_gesture.text() }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = edit).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlaylistArtwork(row.playlist.artwork)
        Column(Modifier.padding(start = 14.dp)) {
            Text(row.playlist.name, style = MaterialTheme.typography.titleMedium)
            Text(
                Res.string.added_count.text(gestures, row.additions),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditPlaylistDialog(
    state: PlaylistsState,
    editor: PlaylistEditor,
    change: (PlaylistEditor?) -> Unit,
    save: () -> Unit
) {
    val creating = editor.target == null
    val playlist = state.row(editor.target)?.playlist
    val duplicate = state.hasDuplicateName(editor)
    val changed = creating || editor.cover != null || editor.name.trim() != playlist?.name
    val canSave = editor.name.isNotBlank() && !duplicate && changed
    val pick = rememberCoverPicker(
        { change(editor.copy(cover = it, error = null)) },
        { change(editor.copy(error = Res.string.cover_error)) }
    )
    AlertDialog(
        onDismissRequest = { change(null) },
        title = { Text((if (creating) Res.string.new_playlist else Res.string.edit_playlist).text()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    editor.name,
                    { if (it.length <= MAX_PLAYLIST_NAME_LENGTH) change(editor.copy(name = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !editor.saving,
                    label = { Text(Res.string.name.text()) },
                    singleLine = true,
                    isError = duplicate,
                    supportingText = if (duplicate) ({ Text(Res.string.duplicate.text()) }) else null
                )
                CoverTarget(editor.cover ?: playlist?.artwork, !editor.saving, pick)
                editor.error?.let { Text(it.text(), color = MaterialTheme.colorScheme.error) }
                if (editor.saving) LinearProgressIndicator()
            }
        },
        confirmButton = {
            Button(
                save,
                enabled = !editor.saving && canSave
            ) {
                Text((if (creating) Res.string.create else Res.string.save).text())
            }
        },
        dismissButton = { TextButton({ change(null) }, enabled = !editor.saving) { Text(Res.string.cancel.text()) } }
    )
}

@Composable
private fun CoverTarget(image: Any?, enabled: Boolean, pick: () -> Unit) {
    val coverLabel = Res.string.gallery.text()
    Box(
        Modifier.fillMaxWidth().height(112.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, role = Role.Button, onClick = pick)
            .semantics { contentDescription = coverLabel },
        contentAlignment = Alignment.Center
    ) {
        if (image == null) {
            AddPhotoIcon()
        } else {
            PlaylistArtwork(image, 88.dp)
        }
    }
}
