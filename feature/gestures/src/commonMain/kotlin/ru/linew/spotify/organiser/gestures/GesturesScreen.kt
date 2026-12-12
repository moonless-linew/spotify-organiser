package ru.linew.spotify.organiser.gestures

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
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.label
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.components.safeHorizontalPadding
import ru.linew.spotify.organiser.ui.icons.GestureArrow

@Composable
fun GesturesScreen(settings: ReviewSettings, edit: (Direction) -> Unit, toggle: (Direction) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
        Direction.entries.forEach { direction ->
            val title = direction.title.text()
            val binding = settings.bindings.getValue(direction)
            Row(
                Modifier.fillMaxWidth().testTag("gesture-${direction.name}").clickable(role = Role.Button) {
                    edit(direction)
                }.safeHorizontalPadding().padding(start = 16.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GestureArrow(direction.ordinal * 45f)
                Column(Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, bottom = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(settings.label(binding.action).text(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    binding.enabled,
                    { toggle(direction) },
                    modifier = Modifier.semantics { contentDescription = title }
                )
            }
            HorizontalDivider()
        }
    }
}
