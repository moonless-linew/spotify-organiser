package ru.linew.spotify.organiser.settings.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.settings.presentation.SettingsState
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.cancel
import ru.linew.spotify.organiser.strings.confirm_reset
import ru.linew.spotify.organiser.strings.reset_failed
import ru.linew.spotify.organiser.strings.reset_history
import ru.linew.spotify.organiser.strings.reset_message
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.components.safeHorizontalPadding
import ru.linew.spotify.organiser.ui.icons.UndoIcon

@Composable
fun SettingsScreen(state: SettingsState, reset: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    Column {
        ListItem(
            headlineContent = { Text(Res.string.reset_history.text()) },
            leadingContent = { UndoIcon(Modifier.size(24.dp)) },
            modifier = Modifier.fillMaxWidth().safeHorizontalPadding().alpha(if (state.canReset) 1f else .38f)
                .clickable(enabled = state.canReset, role = Role.Button) { confirming = true },
        )
        HorizontalDivider()
        if (state.failed) {
            Text(
                Res.string.reset_failed.text(),
                Modifier.safeHorizontalPadding().padding(16.dp),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(Res.string.reset_history.text()) },
            text = { Text(Res.string.reset_message.text()) },
            confirmButton = {
                TextButton(enabled = state.canReset, onClick = {
                    confirming = false
                    reset()
                }) { Text(Res.string.confirm_reset.text()) }
            },
            dismissButton = { TextButton({ confirming = false }) { Text(Res.string.cancel.text()) } },
        )
    }
}
