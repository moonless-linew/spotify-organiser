package ru.linew.spotify.organiser.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.undo
import ru.linew.spotify.organiser.ui.icons.UndoIcon

@Composable
fun UndoButton(visible: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val turn = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var flipping by remember { mutableStateOf(false) }
    if (visible || flipping) {
        TextButton(onClick = {
            flipping = true
            scope.launch {
                try {
                    turn.snapTo(0f)
                    turn.animateTo(-360f, tween(450))
                } finally {
                    flipping = false
                }
            }
            onClick()
        }, enabled = visible && enabled && !flipping) {
            UndoIcon(Modifier.graphicsLayer { rotationZ = turn.value })
            Spacer(Modifier.width(4.dp))
            Text(Res.string.undo.text())
        }
    }
}
