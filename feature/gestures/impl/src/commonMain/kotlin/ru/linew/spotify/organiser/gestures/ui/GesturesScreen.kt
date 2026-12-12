package ru.linew.spotify.organiser.gestures.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.gestures.presentation.GesturesState
import ru.linew.spotify.organiser.gestures.presentation.GesturesState.Companion.GESTURE_TAG_PREFIX
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.components.safeHorizontalPadding
import ru.linew.spotify.organiser.ui.icons.GestureArrow

@Composable
fun GesturesScreen(state: GesturesState, edit: (Direction) -> Unit, toggle: (Direction) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
        state.rows.forEach { (direction, label, enabled) ->
            val title = direction.title.text()
            Row(
                Modifier.fillMaxWidth().testTag(GESTURE_TAG_PREFIX + direction.name).clickable(role = Role.Button) {
                    edit(direction)
                }.safeHorizontalPadding().padding(start = 16.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GestureArrow(direction.ordinal * 45f)
                Column(Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, bottom = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(label.text(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    enabled,
                    { toggle(direction) },
                    modifier = Modifier.semantics { contentDescription = title }
                )
            }
            HorizontalDivider()
        }
    }
}
