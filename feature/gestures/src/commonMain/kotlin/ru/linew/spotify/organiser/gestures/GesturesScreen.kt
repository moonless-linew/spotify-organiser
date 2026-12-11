package ru.linew.spotify.organiser.gestures

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.gesture_hint
import ru.linew.spotify.organiser.strings.gestures
import ru.linew.spotify.organiser.strings.text

@Composable
fun GesturesScreen(settings: ReviewSettings, edit: (Direction) -> Unit, toggle: (Direction) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text(Res.string.gestures.text(), style = MaterialTheme.typography.headlineLarge)
        Text(Res.string.gesture_hint.text(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Direction.entries.forEach { direction ->
            val title = direction.title.text()
            val binding = settings.bindings.getValue(direction)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).testTag("gesture-${direction.name}").clickable(role = Role.Button) {
                        edit(direction)
                    }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        ru.linew.spotify.organiser.ui.icons.GestureArrow(direction.ordinal * 45f)
                    }
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(settings.label(binding.action).text(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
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
