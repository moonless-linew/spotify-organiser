package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import ru.linew.spotify.organiser.review.presentation.DeckState
import ru.linew.spotify.organiser.review.presentation.ReviewEvent
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.apply

@Composable
internal fun rememberDeckInput(
    track: Track,
    state: DeckState,
    animation: DeckMotion,
    send: (ReviewEvent) -> Unit,
): DeckInput {
    val latest by rememberUpdatedState(state)
    val dispatch by rememberUpdatedState(send)
    val haptics = LocalHapticFeedback.current

    return remember(track, animation, haptics) {
        DeckInput(animation, haptics, { latest }, { dispatch(it) })
    }
}

internal class DeckInput(
    private val animation: DeckMotion,
    private val haptics: HapticFeedback,
    private val state: () -> DeckState,
    private val send: (ReviewEvent) -> Unit,
) {
    var drag by mutableStateOf(Offset.Zero)
        private set
    var pressed by mutableStateOf(false)
        private set

    val callbacks = CardGestureCallbacks(
        selecting = { state().draft != null },
        hold = ::hold,
        onPressChanged = { pressed = it },
        move = { drag = it },
        swipe = ::swipe,
    )

    fun hold(): Boolean {
        val current = state()
        val selecting = current.draft == null
        val canHold = !selecting || current.gestures.active.isNotEmpty()
        if (animation.active || !current.acceptsSwipes || !canHold) return false

        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        send(if (selecting) ReviewEvent.Hold else ReviewEvent.Cancel)
        return selecting
    }

    fun applyAction(intent: ReviewEvent, delta: Offset): Boolean {
        val current = state()
        if (animation.active || !current.acceptsSwipes) return false

        val advances = animation.apply(current, intent, delta, drag, haptics)
        send(intent)
        return advances
    }

    private fun swipe(delta: Offset): Boolean {
        val direction = state().gestures.nearest(delta.x, delta.y) ?: return false
        val unit = delta / delta.getDistance()
        return applyAction(ReviewEvent.Swipe(direction, SwipeVector(unit.x, unit.y)), delta)
    }
}
