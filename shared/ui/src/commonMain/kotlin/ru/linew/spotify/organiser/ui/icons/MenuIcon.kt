package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

@Composable
fun MenuIcon() {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(23.dp)) {
        for (fraction in listOf(.25f, .5f, .75f)) {
            drawLine(
                ink,
                Offset(0f, size.height * fraction),
                Offset(size.width, size.height * fraction),
                2.dp.toPx()
            )
        }
    }
}
