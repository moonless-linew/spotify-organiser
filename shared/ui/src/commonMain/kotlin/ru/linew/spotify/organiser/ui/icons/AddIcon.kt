package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

@Composable
fun AddIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val arm = 7.dp.toPx()
        val stroke = 2.dp.toPx()
        drawLine(color, center - Offset(arm, 0f), center + Offset(arm, 0f), stroke)
        drawLine(color, center - Offset(0f, arm), center + Offset(0f, arm), stroke)
    }
}
