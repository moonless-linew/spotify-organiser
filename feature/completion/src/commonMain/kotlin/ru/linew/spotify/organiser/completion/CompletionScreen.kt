package ru.linew.spotify.organiser.completion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.all_reviewed
import ru.linew.spotify.organiser.strings.complete
import ru.linew.spotify.organiser.strings.restart
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.undo_last
import ru.linew.spotify.organiser.ui.icons.CompletionRecord

@Composable
fun CompletionScreen(undo: () -> Unit, replay: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        if (maxWidth > maxHeight && maxHeight < 480.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                CompletionRecord()
                CompletionActions(undo, replay, Modifier.verticalScroll(rememberScrollState()))
            }
        } else {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompletionRecord()
                CompletionActions(undo, replay)
            }
        }
    }
}

@Composable
private fun CompletionActions(undo: () -> Unit, replay: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(Res.string.complete.text(), style = MaterialTheme.typography.headlineLarge)
        LinearProgressIndicator(progress = { 1f }, modifier = Modifier.width(180.dp))
        Text(Res.string.all_reviewed.text(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(undo) { Text(Res.string.undo_last.text()) }
        TextButton(replay) { Text(Res.string.restart.text()) }
    }
}
