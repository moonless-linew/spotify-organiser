package ru.linew.spotify.organiser.review.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.review.presentation.DeckState
import ru.linew.spotify.organiser.review.presentation.HistoryState
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.first_swipe
import ru.linew.spotify.organiser.strings.history
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.undo
import ru.linew.spotify.organiser.ui.components.UndoButton
import ru.linew.spotify.organiser.ui.icons.GestureArrow

@Composable
internal fun RecentGestures(state: DeckState, canUndo: Boolean, undo: () -> Unit, available: Dp) {
    val count = state.history.count
    val recent = state.history.recent

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        val bounds = if (count == 0) Modifier else Modifier.heightIn(max = available.coerceAtLeast(60.dp))
        Column(bounds.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(Res.string.history.text(), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                UndoButton(visible = count > 0, enabled = canUndo, onClick = undo)
            }

            if (count == 0) {
                Text(
                    Res.string.first_swipe.text(),
                    Modifier.padding(bottom = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FittingHistoryRows(recent) { (track, label, direction) ->
                    HistoryRow(track, direction, label.text())
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(track: Track, direction: Direction?, label: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            direction?.let { GestureArrow(it.ordinal * 45f) }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                track.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOf(track.firstArtist, label)
                    .filter(String::isNotBlank).joinToString(HistoryState.LABEL_SEPARATOR),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun <T> FittingHistoryRows(items: Sequence<T>, row: @Composable (T) -> Unit) {
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val natural = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val visible = mutableListOf<Placeable>()
        var height = 0
        for ((index, item) in items.withIndex()) {
            val measured = subcompose(index) { row(item) }.single().measure(natural)
            if (measured.height > constraints.maxHeight - height) break
            visible.add(measured)
            height += measured.height
        }
        layout(constraints.maxWidth, height) {
            var y = 0
            for (item in visible) {
                item.placeRelative(0, y)
                y += item.height
            }
        }
    }
}
