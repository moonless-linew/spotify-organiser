package ru.linew.spotify.organiser.review

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.presentation.ApplySelection
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewIntent
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.SwipeCard

private const val FLIGHT_MILLIS = 230

internal class DeckMotion {
    var departure by mutableStateOf<Departure?>(null)
        private set
    var returning by mutableStateOf<SwipeVector?>(null)
        private set
    val flight = Animatable(0f)
    val active get() = departure != null || returning != null

    fun undo(state: ReviewState, dispatch: () -> Unit) {
        val card = state.history.lastOrNull() ?: return
        if (!active) {
            returning = card.exit
            dispatch()
        }
    }

    suspend fun animate() {
        if (active) {
            flight.snapTo(0f)
            flight.animateTo(1f, tween(FLIGHT_MILLIS))
            departure = null
            returning = null
            flight.snapTo(0f)
        }
    }

    fun apply(
        state: ReviewState,
        intent: ReviewIntent,
        release: Offset,
        drag: Offset,
        haptics: HapticFeedback
    ): Boolean {
        val draft = state.draft
        val confirming = intent == ApplySelection ||
            (intent is SwipeCard && state.settings.bindings.getValue(intent.direction).action == SkipTrack)
        val advances = draft == null || (confirming && draft.isNotEmpty())
        if (advances) {
            departure = Departure(state, release, drag)
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        } else if (!confirming) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        return advances
    }
}
