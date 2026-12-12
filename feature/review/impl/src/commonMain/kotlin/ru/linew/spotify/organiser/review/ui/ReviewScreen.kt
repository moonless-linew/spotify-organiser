package ru.linew.spotify.organiser.review.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.review.presentation.DeckState
import ru.linew.spotify.organiser.review.presentation.ReviewEvent
import ru.linew.spotify.organiser.review.presentation.ReviewUiState
import ru.linew.spotify.organiser.review.ui.components.DeckMotion
import ru.linew.spotify.organiser.review.ui.components.ImportingLibrary
import ru.linew.spotify.organiser.review.ui.components.MULTI_SELECTION_ENABLED
import ru.linew.spotify.organiser.review.ui.components.PlaybackErrorDialog
import ru.linew.spotify.organiser.review.ui.components.RecentGestures
import ru.linew.spotify.organiser.review.ui.components.ReviewCardLayers
import ru.linew.spotify.organiser.review.ui.components.ReviewDeckLayout
import ru.linew.spotify.organiser.review.ui.components.ReviewProgress
import ru.linew.spotify.organiser.review.ui.components.TrackPlaybackButton
import ru.linew.spotify.organiser.review.ui.components.cardGestures
import ru.linew.spotify.organiser.review.ui.components.rememberDeckInput
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.apply
import ru.linew.spotify.organiser.strings.cancel
import ru.linew.spotify.organiser.strings.choose_actions
import ru.linew.spotify.organiser.strings.liked
import ru.linew.spotify.organiser.strings.no_tracks
import ru.linew.spotify.organiser.strings.refresh
import ru.linew.spotify.organiser.strings.retry
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.undo
import ru.linew.spotify.organiser.strings.write_error

@Composable
fun ReviewScreen(
    state: ReviewUiState,
    send: (ReviewEvent) -> Unit,
    completed: @Composable (animateUndo: (() -> Unit) -> Unit) -> Unit,
) {
    val (deck, playback) = state

    Column {
        if (deck.writeFailed) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Res.string.write_error.text(), Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                TextButton({ send(ReviewEvent.RetryWrite) }) { Text(Res.string.retry.text()) }
            }
        }

        val loadError = deck.library.error
        if (loadError != null && deck.library.refreshing && deck.library.imported > 0) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(loadError.text(), Modifier.weight(1f))
                TextButton({ send(ReviewEvent.RetryLibrary) }) { Text(Res.string.retry.text()) }
            }
        }

        playback.error?.let { PlaybackErrorDialog(it) { send(ReviewEvent.DismissPlaybackError) } }
        ReviewDeck(deck, send, completed) { track, active ->
            TrackPlaybackButton(track, playback, active) { item, playing ->
                send(ReviewEvent.Playback(item, playing))
            }
        }
    }
}

@Composable
private fun ReviewDeck(
    state: DeckState,
    send: (ReviewEvent) -> Unit,
    completed: @Composable (animateUndo: (() -> Unit) -> Unit) -> Unit,
    buttons: @Composable (Track, Boolean) -> Unit,
) {
    if (ImportingLibrary(state)) return

    val animation = remember { DeckMotion() }
    val animateUndo: (() -> Unit) -> Unit = { animation.undo(state, it) }
    val undo = { animateUndo { send(ReviewEvent.Undo) } }

    LaunchedEffect(animation.departure, animation.returning) { animation.animate() }

    val shown = animation.departure?.card ?: state
    val track = shown.track
    if (track == null) {
        if (!shown.library.importing && shown.history.count > 0) {
            completed(animateUndo)
        } else {
            EmptyDeck(shown, send, undo)
        }
        return
    }

    ActiveDeck(state, shown, animation, send, buttons, undo)
}

@Composable
private fun ActiveDeck(
    state: DeckState,
    shown: DeckState,
    animation: DeckMotion,
    send: (ReviewEvent) -> Unit,
    buttons: @Composable (Track, Boolean) -> Unit,
    undo: () -> Unit,
) {
    val track = requireNotNull(shown.track)
    val canInteract = !animation.active && state.acceptsSwipes
    val input = rememberDeckInput(track, state, animation, send)

    ReviewDeckLayout(
        heading = { ReviewHeading(state) },
        deck = { compact ->
            val accessibilityActions = accessibilityActions(shown, input::hold, input::applyAction)
            Box(
                Modifier.fillMaxWidth()
                    .semantics { customActions = accessibilityActions }
                    .cardGestures(track.id, input.callbacks)
            ) {
                ReviewCardLayers(shown, animation, input.pressed, compact, buttons) { input.drag }
                DraftApplyButton(shown, canInteract) { input.applyAction(ReviewEvent.Apply, Offset(0f, -1f)) }
            }
        },
        controls = { available ->
            RecentGestures(shown, canInteract && state.canUndo, undo, available)
        },
    )
}

@Composable
private fun BoxScope.DraftApplyButton(state: DeckState, canInteract: Boolean, apply: () -> Unit) {
    val draft = state.draft ?: return
    if (state.gestures.active.values.none { it.action == SkipTrack }) {
        Button(
            onClick = apply,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            enabled = draft.isNotEmpty() && canInteract,
        ) { Text(Res.string.apply.text()) }
    }
}

@Composable
private fun EmptyDeck(shown: DeckState, send: (ReviewEvent) -> Unit, undo: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(shown.library.error?.text() ?: Res.string.no_tracks.text(), textAlign = TextAlign.Center)
        TextButton({ send(ReviewEvent.RetryLibrary) }) { Text(Res.string.refresh.text()) }
        if (shown.history.count > 0) TextButton(undo) { Text(Res.string.undo.text()) }
    }
}

@Composable
private fun ReviewHeading(state: DeckState) {
    val reviewed = state.history.count
    val total = state.library.total
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            Res.string.liked.text(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            reviewed.toString() + ReviewUiState.COUNT_SEPARATOR + total,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(6.dp))
    ReviewProgress(reviewed, total)
}

@Composable
private fun accessibilityActions(
    shown: DeckState,
    hold: () -> Boolean,
    applyAction: (ReviewEvent, Offset) -> Boolean,
): List<CustomAccessibilityAction> {
    return buildList {
        if (MULTI_SELECTION_ENABLED) {
            val label = if (shown.draft == null) Res.string.choose_actions else Res.string.cancel
            add(
                CustomAccessibilityAction(label.text()) {
                    hold()
                    true
                }
            )
        }
        val enabled = shown.gestures.active
        enabled.forEach { (dir, binding) ->
            val label =
                if (shown.draft != null && binding.action == SkipTrack) {
                    Res.string.apply.text()
                } else {
                    binding.label.text()
                }
            add(
                CustomAccessibilityAction(dir.title.text() + ReviewUiState.ACTION_SEPARATOR + label) {
                    val exit = SwipeVector.forDirection(dir)
                    applyAction(ReviewEvent.Swipe(dir, exit), Offset(exit.x, exit.y))
                    true
                }
            )
        }
    }
}
