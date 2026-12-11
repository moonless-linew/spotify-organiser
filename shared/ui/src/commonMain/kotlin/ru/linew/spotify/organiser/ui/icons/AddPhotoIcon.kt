package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun AddPhotoIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(32.dp)) {
        val unit = size.minDimension / 24
        fun point(x: Int, y: Int) = Offset(x * unit, y * unit)
        drawRoundRect(color, point(2, 7), Size(16 * unit, 14 * unit), CornerRadius(2 * unit), style = Stroke(unit))
        drawCircle(color, 1.5f * unit, point(7, 11))
        drawLine(color, point(4, 19), point(11, 13), unit)
        drawLine(color, point(11, 13), point(17, 18), unit)
        drawLine(color, point(19, 1), point(19, 9), 1.5f * unit)
        drawLine(color, point(15, 5), point(23, 5), 1.5f * unit)
    }
}
