package ru.linew.spotify.organiser.ui.icons

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ShuffleLoadingCards() {
    val phase =
        rememberInfiniteTransition(label = ShuffleAnimation.SHUFFLE)
            .animateFloat(
                0f,
                1f,
                infiniteRepeatable(tween(1600, easing = LinearEasing)),
                label = ShuffleAnimation.CARDS,
            )
    val palette = MaterialTheme.colorScheme
    Canvas(Modifier.size(112.dp, 96.dp)) {
        val width = size.width * .46f
        val height = size.height * .68f
        for (layer in 0..2) {
            val wave = sin(phase.value * 2 * PI + layer * 2 * PI / 3).toFloat()
            val origin =
                Offset(
                    center.x - width / 2 + wave * width * .28f,
                    center.y - height / 2 + layer * 2.dp.toPx(),
                )
            val corner = CornerRadius(8.dp.toPx())
            rotate(wave * 13f, origin + Offset(width / 2, height / 2)) {
                drawRoundRect(
                    if (layer == 2) palette.primaryContainer else palette.surfaceContainerHigh,
                    origin,
                    Size(width, height),
                    corner,
                )
                drawRoundRect(
                    palette.outline,
                    origin,
                    Size(width, height),
                    corner,
                    style = Stroke(1.5.dp.toPx()),
                )
            }
        }
    }
}

private object ShuffleAnimation {
    const val SHUFFLE = "Shuffle"
    const val CARDS = "Cards"
}
