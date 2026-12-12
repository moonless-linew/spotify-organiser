package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

@Composable
fun PlayIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val triangle = Path().apply {
            moveTo(size.width * .29f, size.height * .13f)
            lineTo(size.width * .86f, size.height * .5f)
            lineTo(size.width * .29f, size.height * .87f)
            close()
        }
        drawPath(triangle, color)
    }
}
