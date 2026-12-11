package ru.linew.spotify.organiser.ui.icons

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CompletionRecord() {
    val turn by rememberInfiniteTransition().animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(8000, easing = LinearEasing))
    )
    Canvas(Modifier.size(144.dp)) {
        val r = size.minDimension / 2
        drawCircle(Color(0xff1a231e), r)
        rotate(turn) {
            repeat(10) { groove ->
                val path = Path()
                for (step in 0..96) {
                    val a = 2 * PI * step / 96
                    val radius = r * (.36 + groove * .064 + .015 * sin(3 * a + groove * .15))
                    val x = center.x + (radius * cos(a)).toFloat()
                    val y = center.y + (radius * sin(a)).toFloat()
                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, Color(0xff576a58), style = Stroke(r * .012f))
            }
            drawCircle(Color(0xffb8f9ad), r * .26f)
            drawCircle(Color(0xff597c55), r * .027f, center + Offset(-r * .1f, -r * .12f))
        }
        drawCircle(Color(0xff18221f), r * .035f)
    }
}
