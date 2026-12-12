package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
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
import ru.linew.spotify.organiser.review.presentation.DeckState

@Composable
internal fun TrackStack(
    shown: DeckState,
    animation: DeckMotion,
    focus: Float,
    dragOffset: Offset,
    compact: Boolean,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val frontIndex = shown.history.count
    val blurSupported = remember { BlurEffect(1f, 1f).isSupported() }

    for (depth in shown.cards.indices.reversed()) key(shown.cards[depth].id) {
        val entrance = remember { Animatable(0f) }
        LaunchedEffect(Unit) { entrance.animateTo(1f, tween(180)) }

        val index = frontIndex + depth
        val isFront = depth == 0
        val layer = cardLayer(shown, animation, dragOffset, depth, index, entrance)
        val contentEffect = if (isFront || !blurSupported) Modifier else rearBlur(focus, depth, animation)

        TrackCard(
            shown.cards[depth],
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

@Composable
private fun cardLayer(
    shown: DeckState,
    animation: DeckMotion,
    dragOffset: Offset,
    depth: Int,
    index: Int,
    entrance: Animatable<Float, AnimationVector1D>,
): Modifier {
    val departure = animation.departure
    val returning = animation.returning

    return Modifier.graphicsLayer {
        val progress = when {
            returning != null -> 1f - animation.flight.value
            departure != null -> animation.flight.value
            else -> 0f
        }

        if (depth == 0) {
            val offset = foregroundOffset(shown, animation, dragOffset, 120.dp.toPx() * progress, progress)
            translationX = offset.x
            translationY = offset.y
            rotationZ = (offset.x / size.width * 24).coerceIn(-12f, 12f)
            alpha = entrance.value * (1 - progress)
        } else {
            val level = depth - progress
            val tilt = if (index % 2 == 1) 3f else -3f
            rotationZ = tilt * level
            translationY = 6.dp.toPx() * level
            alpha = entrance.value
        }
    }
}

@Composable
private fun rearBlur(focus: Float, depth: Int, animation: DeckMotion) = Modifier.graphicsLayer {
    val radius = 6.dp.toPx() * focus * (depth - animation.flight.value).coerceIn(0f, 1f)
    renderEffect = if (radius > 0f) BlurEffect(radius, radius) else null
}

private fun foregroundOffset(
    state: DeckState,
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
