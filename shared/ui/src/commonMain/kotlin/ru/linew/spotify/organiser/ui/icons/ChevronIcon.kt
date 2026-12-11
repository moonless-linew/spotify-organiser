package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

@Composable
fun ChevronIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(18.dp)) {
        val end = Offset(size.width * .63f, center.y)
        for (y in listOf(.24f, .76f)) {
            drawLine(color, Offset(size.width * .36f, size.height * y), end, 2.dp.toPx(), StrokeCap.Round)
        }
    }
}
