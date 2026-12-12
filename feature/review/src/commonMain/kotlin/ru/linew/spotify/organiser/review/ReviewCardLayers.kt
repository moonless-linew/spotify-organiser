package ru.linew.spotify.organiser.review

import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.label
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.apply
import ru.linew.spotify.organiser.strings.no_gestures
import ru.linew.spotify.organiser.strings.remove_selection
import ru.linew.spotify.organiser.strings.review
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.icons.GestureArrow

@Composable
private fun Chip(text: String, error: Boolean = false, direction: Direction? = null) {
    val ink = if (error) MaterialTheme.colorScheme.onError else Color(0xff192219)
    Row(
        Modifier.background(
            if (error) MaterialTheme.colorScheme.error else Color(0xffb8f9ad),
            RoundedCornerShape(9.dp),
        ).padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (direction != null) {
            CompositionLocalProvider(LocalContentColor provides ink) {
                GestureArrow(direction.ordinal * 45f, Modifier.size(16.dp))
            }
        }
        Text(
            text,
            color = ink,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BoxScope.CardChips(
    shown: ReviewState,
    cue: Direction?,
    alignment: Alignment,
    noGestures: Boolean,
) {
    val draft = shown.draft
    if (!draft.isNullOrEmpty()) {
        FlowRow(
            Modifier.align(Alignment.BottomStart).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            draft.forEach { Chip(shown.settings.label(it).text()) }
        }
    }
    if (noGestures) {
        Box(Modifier.align(alignment).padding(8.dp)) {
            Chip(Res.string.no_gestures.text(), error = true)
        }
    }
    if (cue != null) {
        val action = shown.settings.bindings.getValue(cue).action
        val label =
            when {
                draft != null && action == SkipTrack -> Res.string.apply.text()
                draft != null && action in draft ->
                    Res.string.remove_selection.text(shown.settings.label(action).text())
                else -> shown.settings.label(action).text()
            }
        Box(Modifier.align(alignment).padding(8.dp)) {
            Chip(label, direction = cue)
        }
    }
}

@Composable
private fun showSwipeGuide(
    trackId: String,
    dragging: Boolean,
    hasCue: Boolean,
): Boolean {
    var visible by remember(trackId, dragging) { mutableStateOf(false) }
    LaunchedEffect(trackId, dragging, hasCue) {
        if (dragging && hasCue && !visible) {
            delay(1_000L)
            visible = true
        }
    }
    return visible
}

@Composable
internal fun BoxScope.ReviewCardLayers(
    shown: ReviewState,
    animation: DeckMotion,
    pressed: Boolean,
    compact: Boolean,
    buttons: @Composable (Track, Boolean) -> Unit,
    readDrag: () -> Offset
) {
    val motion = animation.active
    val track = requireNotNull(shown.track)
    val haptics = LocalHapticFeedback.current
    val drag = readDrag()
    val dragOffset by
        animateValueAsState(
            drag,
            Offset.VectorConverter,
            animationSpec = if (pressed) snap() else tween(200),
        )
    val density = LocalDensity.current
    val beyondCue = drag.getDistance() >= with(density) { swipeThreshold.toPx() }
    val dragging = pressed && !motion
    val cue = if (beyondCue) shown.settings.nearest(drag.x, drag.y) else null
    val draggingWithCue = dragging && cue != null
    LaunchedEffect(cue, pressed) {
        if (draggingWithCue) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }
    val guideVisible =
        showSwipeGuide(track.id, dragging, cue != null)
    val chipAlignment = swipeChipAlignment(drag)
    val draft = shown.draft
    val focus by
        animateFloatAsState(
            targetValue = if (pressed || draft != null || motion) 1f else 0f,
            animationSpec = tween(100),
        )
    TrackStack(shown, animation, focus, dragOffset, compact) {
        buttons(track, !motion)
        OpenTrackButton(track, !motion, Modifier.align(Alignment.TopStart).padding(8.dp))
        CardChips(
            shown,
            cue.takeIf { animation.departure == null },
            chipAlignment,
            dragging && beyondCue && cue == null,
        )
    }
    if (guideVisible) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            SwipeGuide(shown.settings, cue, drag, draft != null, Modifier)
        }
    }
}

@Composable
private fun swipeChipAlignment(drag: Offset): Alignment {
    val chipTravel = with(LocalDensity.current) { 72.dp.toPx() }
    val chipX by animateFloatAsState((-drag.x / chipTravel).coerceIn(-1f, 1f), tween(130))
    val chipY by animateFloatAsState((-drag.y / chipTravel).coerceIn(-1f, 1f), tween(130))
    return BiasAbsoluteAlignment(chipX, chipY)
}
