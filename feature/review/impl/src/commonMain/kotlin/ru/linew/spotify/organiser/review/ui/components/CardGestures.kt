package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

internal val swipeThreshold = 48.dp

internal const val MULTI_SELECTION_ENABLED = false
private const val HOLD_MILLIS = 480L

internal fun Modifier.cardGestures(
    trackKey: String,
    callbacks: CardGestureCallbacks
) = pointerInput(trackKey) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val onButton = down.isConsumed
        callbacks.onPressChanged(true)
        try {
            val selecting = callbacks.selecting()
            val first = when {
                onButton -> awaitButtonDrag(down) ?: return@awaitEachGesture
                MULTI_SELECTION_ENABLED -> awaitInitialMovement(down, callbacks.move)
                else -> down
            }
            val multi = if (first == null) callbacks.hold() else selecting
            if (first == null && !multi) return@awaitEachGesture
            val change = first ?: awaitPointerEvent().changes.first { it.id == down.id }
            trackStroke(down, change, multi, callbacks)
        } finally {
            callbacks.onPressChanged(false)
            callbacks.move(Offset.Zero)
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitButtonDrag(down: PointerInputChange): PointerInputChange? {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        if (change == null || !change.pressed || change.isConsumed) return null
        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) return change
    }
}

private suspend fun AwaitPointerEventScope.awaitInitialMovement(
    down: PointerInputChange,
    move: (Offset) -> Unit,
): PointerInputChange? = withTimeoutOrNull(HOLD_MILLIS) {
    var change = down
    while (change.pressed && (change.position - down.position).getDistance() <= viewConfiguration.touchSlop) {
        change = awaitPointerEvent().changes.first { it.id == down.id }
        if (change.isConsumed) return@withTimeoutOrNull change
        if (change.pressed) move(change.position - down.position)
    }
    change
}

private suspend fun AwaitPointerEventScope.trackStroke(
    down: PointerInputChange,
    first: PointerInputChange,
    multi: Boolean,
    callbacks: CardGestureCallbacks,
) {
    val threshold = swipeThreshold.toPx()
    val centerRadius = 16.dp.toPx()
    var change: PointerInputChange? = first
    var lastStroke: Offset? = null
    while (change != null && !change.isConsumed) {
        val delta = change.position - down.position
        val distance = delta.getDistance()
        if (distance >= threshold) lastStroke = delta
        if (!change.pressed) {
            val stroke = if (multi || distance >= threshold) lastStroke else null
            if (stroke != null) {
                change.consume()
                callbacks.swipe(stroke)
            }
            return
        }
        if (distance > viewConfiguration.touchSlop || multi) change.consume()
        if (multi && distance <= centerRadius && lastStroke != null) {
            if (callbacks.swipe(lastStroke)) return
            lastStroke = null
        }
        callbacks.move(delta)
        val changes = awaitPointerEvent(PointerEventPass.Main).changes
        change = changes.firstOrNull { it.id == down.id }?.takeUnless { changes.count { it.pressed } > 1 }
    }
}
