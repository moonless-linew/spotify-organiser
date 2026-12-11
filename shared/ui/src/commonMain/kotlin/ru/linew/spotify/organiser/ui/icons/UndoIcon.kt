package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun UndoIcon(modifier: Modifier = Modifier) {
    val tint = LocalContentColor.current
    Canvas(modifier.size(18.dp)) {
        val unit = size.minDimension / 24f
        val path = Path().apply {
            moveTo(4.5f * unit, 10 * unit)
            cubicTo(6 * unit, 5 * unit, 13 * unit, 3 * unit, 17 * unit, 6 * unit)
            cubicTo(23 * unit, 10 * unit, 21 * unit, 20 * unit, 13 * unit, 20 * unit)
            lineTo(10 * unit, 20 * unit)
            moveTo(4 * unit, 4 * unit)
            lineTo(4 * unit, 10.5f * unit)
            lineTo(10.5f * unit, 10.5f * unit)
        }
        drawPath(path, tint, style = Stroke(2 * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
