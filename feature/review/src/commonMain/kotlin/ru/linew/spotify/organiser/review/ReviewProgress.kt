package ru.linew.spotify.organiser.review

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.progress
import ru.linew.spotify.organiser.strings.text
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun ReviewProgress(reviewed: Int, total: Int) {
    val fraction = (reviewed.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    val fill by animateFloatAsState(fraction, tween(240), label = "Review progress")
    val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
    val ink = if (dark) Color(0xffcbb8fa) else Color(0xff675397)
    val track = if (dark) Color(0xff484057) else Color(0xffe2dff7)
    val description = Res.string.progress.text()
    Canvas(
        Modifier.fillMaxWidth().height(18.dp).progressSemantics(fraction)
            .semantics { contentDescription = description }
    ) {
        val stroke = 5.dp.toPx()
        val start = stroke / 2
        val end = size.width - start
        if (end <= start) return@Canvas
        val tip = start + (end - start) * fill
        val trackStart = if (fill == 0f) start else tip + stroke + 3.dp.toPx()
        if (trackStart <= end) {
            drawLine(track, Offset(trackStart, center.y), Offset(end, center.y), stroke, StrokeCap.Round)
            drawCircle(ink, 1.5.dp.toPx(), Offset(end, center.y))
        }
        if (fill > 0f) {
            val wavelength = 26.dp.toPx()
            val amplitude = 2.4.dp.toPx()
            val path = Path().apply { moveTo(start, center.y) }
            var x = start
            while (x < tip) {
                x = minOf(x + 1.dp.toPx(), tip)
                path.lineTo(x, center.y + amplitude * sin((x - start) * 2 * PI / wavelength).toFloat())
            }
            drawPath(path, ink, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
    }
}
