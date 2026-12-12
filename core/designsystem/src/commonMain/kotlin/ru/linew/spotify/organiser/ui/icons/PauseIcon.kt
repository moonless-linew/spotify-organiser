package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

@Composable
fun PauseIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val bar = Size(size.width / 5, size.height * .7f)
        val top = (size.height - bar.height) / 2
        drawRect(color, Offset(size.width * .23f, top), bar)
        drawRect(color, Offset(size.width * .57f, top), bar)
    }
}
