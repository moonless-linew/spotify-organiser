package ru.linew.spotify.organiser.review

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.strings.review

@Composable
internal fun TrackStack(
    shown: ReviewState,
    animation: DeckMotion,
    focus: Float,
    dragOffset: Offset,
    compact: Boolean,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val departure = animation.departure
    val returning = animation.returning
    val frontIndex = shown.history.size
    val blurSupported = remember { BlurEffect(1f, 1f).isSupported() }
    val backIndex = minOf(frontIndex + 2, shown.tracks.lastIndex)
    for (index in backIndex downTo frontIndex) key(shown.tracks[index].id) {
        val entrance = remember { Animatable(0f) }
        LaunchedEffect(Unit) { entrance.animateTo(1f, tween(180)) }
        val depth = index - frontIndex
        val isFront = depth == 0
        val layer =
            Modifier.graphicsLayer {
                val progress =
                    when {
                        returning != null -> 1f - animation.flight.value
                        departure != null -> animation.flight.value
                        else -> 0f
                    }
                alpha = entrance.value
                if (isFront) {
                    val offset =
                        foregroundOffset(
                            shown,
                            animation,
                            dragOffset,
                            120.dp.toPx() * progress,
                            progress,
                        )
                    translationX = offset.x
                    translationY = offset.y
                    rotationZ = (offset.x / size.width * 24).coerceIn(-12f, 12f)
                    alpha = entrance.value * (1 - progress)
                } else {
                    val level = depth - progress
                    val tilt = if (index % 2 == 1) 3f else -3f
                    rotationZ = tilt * level
                    translationY = 6.dp.toPx() * level
                }
            }
        val contentEffect =
            if (isFront || !blurSupported) {
                Modifier
            } else {
                Modifier.graphicsLayer {
                    val radius =
                        6.dp.toPx() * focus * (depth - animation.flight.value).coerceIn(0f, 1f)
                    renderEffect = if (radius > 0f) BlurEffect(radius, radius) else null
                }
            }
        TrackCard(
            shown.tracks[index],
            if (isFront) layer else layer.clearAndSetSemantics {},
            contentEffect,
            compact,
        ) {
            if (isFront) {
                overlay()
            }
        }
    }
}

private fun foregroundOffset(
    state: ReviewState,
    animation: DeckMotion,
    drag: Offset,
    distance: Float,
    progress: Float,
): Offset {
    val returning = animation.returning
    val leaving = animation.departure
    val follow = if (state.draft == null) BROWSE_DRAG_SCALE else SELECT_DRAG_SCALE
    return when {
        returning != null -> Offset(returning.x, returning.y) * distance
        leaving == null -> drag * follow
        else ->
            leaving.drag * (follow * (1 - progress)) +
                leaving.vector * (distance / leaving.vector.getDistance())
    }
}

private const val BROWSE_DRAG_SCALE = .48f
private const val SELECT_DRAG_SCALE = .14f
