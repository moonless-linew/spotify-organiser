package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

@Composable
fun StoryIcon(symbol: StorySymbol, accent: Color, breath: State<Float>) {
    val path = remember(symbol) { PathParser().parsePathString(symbol.path).toPath() }
    Canvas(
        Modifier.fillMaxHeight().aspectRatio(1f).graphicsLayer {
            val amount = breath.value
            scaleX = 1f + 0.035f * amount
            scaleY = scaleX
            translationY = -3.dp.toPx() * amount
        }
    ) {
        val amount = breath.value
        val unit = size.minDimension / 120f
        scale(unit, pivot = Offset.Zero) {
            val pivot = Offset(60f, 60f)
            val origin = Offset(20f, 20f)
            val sleeve = Size(80f, 80f)
            rotate(-15f - 2.5f * amount, pivot) {
                drawRoundRect(accent.copy(alpha = 0.22f + 0.05f * amount), origin, sleeve, CornerRadius(10f))
            }
            rotate(8f + 1.5f * amount, pivot) {
                drawRoundRect(
                    Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.76f)), origin, Offset(100f, 100f)),
                    origin,
                    sleeve,
                    CornerRadius(10f),
                )
                drawCircle(Color(0xFF15241C), 29f, pivot)
                drawCircle(accent.copy(alpha = 0.28f), 25f, pivot, style = Stroke(0.65f))
                drawCircle(accent.copy(alpha = 0.2f), 22.5f, pivot, style = Stroke(0.55f))
                translate(45f, 45f) {
                    scale(1.25f, pivot = Offset.Zero) {
                        drawPath(path, accent, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }
    }
}
