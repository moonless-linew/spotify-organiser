package ru.linew.spotify.organiser.review

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.label
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.apply
import ru.linew.spotify.organiser.strings.guide
import ru.linew.spotify.organiser.strings.text
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val HALF_CIRCLE_DEGREES = 180f

private data class Sector(val direction: Direction, val start: Float, val sweep: Float)

private fun sectors(settings: ReviewSettings): List<Sector> {
    val active =
        Direction.entries.filter { direction ->
            val binding = settings.bindings.getValue(direction)
            binding.enabled && settings.available(binding.action)
        }
    val directions = Direction.entries.size
    val halfCircle = HALF_CIRCLE_DEGREES
    val halfSector = halfCircle / directions
    return active.mapIndexed { index, direction ->
        val before = active[(index + active.size - 1) % active.size]
        val after = active[(index + 1) % active.size]
        val leading =
            if (active.size == 1) {
                halfCircle
            } else {
                (direction.ordinal - before.ordinal + directions) % directions * halfSector
            }
        val trailing =
            if (active.size == 1) {
                halfCircle
            } else {
                (after.ordinal - direction.ordinal + directions) % directions * halfSector
            }
        Sector(
            direction,
            direction.ordinal * (halfSector * 2) - halfCircle / 2 - leading,
            leading + trailing,
        )
    }
}

@Composable
internal fun SwipeGuide(
    settings: ReviewSettings,
    cue: Direction?,
    drag: Offset,
    selecting: Boolean,
    modifier: Modifier,
) {
    val sectors = remember(settings) { sectors(settings) }
    val colors = MaterialTheme.colorScheme
    val description = Res.string.guide.text()
    BoxWithConstraints(
        modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth(.96f)
            .aspectRatio(1f)
            .clip(CircleShape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val diameter = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            for (sector in sectors) {
                val active = sector.direction == cue
                drawArc(
                    if (active) colors.primaryContainer else colors.surfaceContainerHighest,
                    sector.start,
                    sector.sweep,
                    useCenter = true,
                )
                val angle = sector.start * PI / 180
                val edge = Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (size.width / 2)
                if (sectors.size > 1) {
                    drawLine(colors.outlineVariant, center, center + edge, 1.dp.toPx())
                }
            }
            drawCircle(colors.outline, size.width / 2, style = Stroke(2.dp.toPx()))
            val marker = if (cue == null) Offset.Zero else drag / drag.getDistance() * (size.width * .13f)
            drawLine(colors.primary, center, center + marker, 2.dp.toPx())
            drawCircle(colors.primary, 3.5.dp.toPx(), center + marker)
        }
        for (sector in sectors) {
            val direction = sector.direction
            val angle = (sector.start + sector.sweep / 2) * PI / 180
            val action = settings.bindings.getValue(direction).action
            val label =
                if (selecting && action == SkipTrack) {
                    Res.string.apply.text()
                } else {
                    settings.label(action).text()
                }
            val active = direction == cue
            Column(
                Modifier.offset(
                    x = diameter * (.32f * cos(angle).toFloat()),
                    y = diameter * (.32f * sin(angle).toFloat()),
                )
                    .width(diameter * .29f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ru.linew.spotify.organiser.ui.icons.GestureArrow(direction.ordinal * 45f)
                Text(
                    label,
                    color = if (active) colors.onPrimaryContainer else colors.onSurface,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
