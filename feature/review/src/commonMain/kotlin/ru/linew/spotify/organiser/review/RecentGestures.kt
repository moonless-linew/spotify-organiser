package ru.linew.spotify.organiser.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.reviewcore.domain.label
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.first_swipe
import ru.linew.spotify.organiser.strings.history
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.undo
import ru.linew.spotify.organiser.ui.components.UndoButton
import ru.linew.spotify.organiser.ui.icons.GestureArrow

@Composable
internal fun RecentGestures(state: ReviewState, canUndo: Boolean, undo: () -> Unit) {
    val count = state.history.size
    val recent = remember(state.history, state.tracks) {
        state.history.indices.reversed().asSequence().flatMap { index ->
            state.history[index].gestures.entries.toList().asReversed().asSequence().map {
                Triple(state.tracks[index].title, it.key, it.value)
            }
        }.take(3).toList()
    }
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(Res.string.history.text(), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                UndoButton(visible = count > 0 && state.draft == null, enabled = canUndo, onClick = undo)
            }
            if (count == 0) {
                Text(
                    Res.string.first_swipe.text(),
                    Modifier.padding(bottom = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            for ((track, action, direction) in recent) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        direction?.let { GestureArrow(it.ordinal * 45f) }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            track,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            state.settings.label(action).text(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
