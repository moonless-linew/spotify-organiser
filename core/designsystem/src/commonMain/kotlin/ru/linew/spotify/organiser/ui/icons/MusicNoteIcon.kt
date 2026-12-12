package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

@Composable
fun MusicNoteIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(24.dp)) {
        val unit = size.minDimension / 24f
        fun point(x: Int, y: Int) = Offset(x * unit, y * unit)
        drawLine(tint, point(8, 18), point(8, 6), unit * 2, StrokeCap.Round)
        drawLine(tint, point(8, 6), point(19, 3), unit * 2, StrokeCap.Round)
        drawLine(tint, point(19, 3), point(19, 15), unit * 2, StrokeCap.Round)
        drawCircle(tint, unit * 3, point(6, 18))
        drawCircle(tint, unit * 3, point(17, 15))
    }
}
