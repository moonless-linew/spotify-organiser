package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

@Composable
fun GestureArrow(degrees: Float, modifier: Modifier = Modifier) {
    val ink = LocalContentColor.current
    Canvas(modifier.size(22.dp)) {
        val r = size.minDimension * .34f
        rotate(degrees) {
            val tip = center - Offset(0f, r)
            drawLine(ink, center + Offset(0f, r), tip, 2.dp.toPx(), StrokeCap.Round)
            for (side in listOf(-1f, 1f)) {
                drawLine(ink, tip, tip + Offset(side * r * .63f, r * .63f), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
