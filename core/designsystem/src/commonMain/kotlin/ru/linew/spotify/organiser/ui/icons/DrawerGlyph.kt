package ru.linew.spotify.organiser.ui.icons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun DrawerGlyph(destination: DrawerIcon, open: Boolean, replay: Int = 0) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(open, replay) {
        progress.snapTo(0f)
        if (open) progress.animateTo(1f, tween(1320, easing = LinearEasing))
    }

    when (destination) {
        DrawerIcon.Review -> ReviewGlyph(progress.asState())
        DrawerIcon.Gestures -> GesturesGlyph(progress.asState())
        DrawerIcon.Settings -> SettingsGlyph(progress.asState())
        DrawerIcon.ExternalLink -> ExternalLinkGlyph(progress.asState())
        DrawerIcon.SignOut -> SignOutGlyph(progress.asState())
        DrawerIcon.Playlists -> PlaylistsGlyph(progress.asState())
    }
}

private fun DrawScope.point(x: Float, y: Float) = Offset(x, y) * size.minDimension

@Composable
private fun GlyphCanvas(
    progress: State<Float>,
    draw: DrawScope.(Color, Float, Float, Float) -> Unit,
) {
    val tint = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val side = size.minDimension
        val pulse = sin(PI * progress.value).toFloat()

        draw(tint, pulse, side, side * .075f)
    }
}

@Composable
private fun ReviewGlyph(progress: State<Float>) {
    GlyphCanvas(progress) { tint, pulse, side, line ->
        for (layer in 0..2) {
            val spread = (layer - 1) * pulse
            val origin = point(.16f + layer * .075f + spread * .10f, .27f - layer * .075f)
            rotate(spread * 18f, center) {
                drawRoundRect(
                    tint,
                    origin,
                    Size(side * .56f, side * .60f),
                    CornerRadius(side * .08f),
                    style = Stroke(line)
                )
            }
        }
    }
}

@Composable
private fun GesturesGlyph(progress: State<Float>) {
    GlyphCanvas(progress) { tint, pulse, side, line ->
        for (index in 0..2) {
            val y = .22f + index * .28f
            val x = if (index == 1) .72f - .35f * pulse else .30f + .35f * pulse
            drawLine(tint, point(.12f, y), point(.88f, y), line, StrokeCap.Round)
            drawCircle(tint, side * .105f, point(x, y))
        }
    }
}

@Composable
private fun SettingsGlyph(progress: State<Float>) {
    GlyphCanvas(progress) { tint, pulse, side, line ->
        rotate(30f * pulse, center) {
            drawCircle(tint, side * .27f, style = Stroke(line))
            drawCircle(tint, side * .09f)
            repeat(8) { tooth ->
                rotate(tooth * 45f, center) {
                    drawLine(tint, point(.5f, .12f), point(.5f, .22f), line, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun ExternalLinkGlyph(progress: State<Float>) {
    GlyphCanvas(progress) { tint, pulse, side, line ->
        drawLine(tint, point(.18f, .18f), point(.18f, .82f), line, StrokeCap.Round)
        drawLine(tint, point(.18f, .82f), point(.82f, .82f), line, StrokeCap.Round)
        translate(left = side * .05f * pulse, top = -side * .05f * pulse) {
            drawLine(tint, point(.40f, .60f), point(.80f, .20f), line, StrokeCap.Round)
            drawLine(tint, point(.48f, .20f), point(.80f, .20f), line, StrokeCap.Round)
            drawLine(tint, point(.80f, .20f), point(.80f, .52f), line, StrokeCap.Round)
        }
    }
}

@Composable
private fun SignOutGlyph(progress: State<Float>) {
    GlyphCanvas(progress) { tint, pulse, side, line ->
        drawLine(tint, point(.18f, .16f), point(.18f, .84f), line, StrokeCap.Round)
        drawLine(tint, point(.18f, .16f), point(.48f, .16f), line, StrokeCap.Round)
        drawLine(tint, point(.18f, .84f), point(.48f, .84f), line, StrokeCap.Round)
        translate(left = side * .08f * pulse) {
            drawLine(tint, point(.38f, .5f), point(.82f, .5f), line, StrokeCap.Round)
            drawLine(tint, point(.64f, .32f), point(.82f, .5f), line, StrokeCap.Round)
            drawLine(tint, point(.64f, .68f), point(.82f, .5f), line, StrokeCap.Round)
        }
    }
}

@Composable
private fun PlaylistsGlyph(progress: State<Float>) {
    GlyphCanvas(progress) { tint, pulse, side, line ->
        translate(top = -side * .14f * pulse) {
            rotate(-10f * pulse, center) {
                drawLine(tint, point(.34f, .76f), point(.34f, .35f), line, StrokeCap.Round)
                drawLine(tint, point(.34f, .35f), point(.79f, .24f), line, StrokeCap.Round)
                drawLine(tint, point(.79f, .24f), point(.79f, .65f), line, StrokeCap.Round)
                drawCircle(tint, side * .125f, point(.25f, .76f))
                drawCircle(tint, side * .125f, point(.70f, .65f))
            }
        }
    }
}
