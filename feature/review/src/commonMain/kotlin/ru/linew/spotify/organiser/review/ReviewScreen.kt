package ru.linew.spotify.organiser.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.label
import ru.linew.spotify.organiser.reviewcore.presentation.ApplySelection
import ru.linew.spotify.organiser.reviewcore.presentation.CancelSelection
import ru.linew.spotify.organiser.reviewcore.presentation.HoldCard
import ru.linew.spotify.organiser.reviewcore.presentation.RetryLibrary
import ru.linew.spotify.organiser.reviewcore.presentation.RetryReviewWrite
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewIntent
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.SwipeCard
import ru.linew.spotify.organiser.reviewcore.presentation.UndoReview
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.apply
import ru.linew.spotify.organiser.strings.cancel
import ru.linew.spotify.organiser.strings.choose_actions
import ru.linew.spotify.organiser.strings.import_progress
import ru.linew.spotify.organiser.strings.liked
import ru.linew.spotify.organiser.strings.multi_apply
import ru.linew.spotify.organiser.strings.multi_button
import ru.linew.spotify.organiser.strings.no_tracks
import ru.linew.spotify.organiser.strings.refresh
import ru.linew.spotify.organiser.strings.retry
import ru.linew.spotify.organiser.strings.shuffling
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.undo
import ru.linew.spotify.organiser.strings.write_error
import ru.linew.spotify.organiser.ui.icons.ShuffleLoadingCards
import ru.linew.spotify.organiser.ui.icons.gestureSymbol

@Composable
fun ReviewScreen(
    state: ReviewState,
    send: (ReviewIntent) -> Unit,
    completed: @Composable (animateUndo: (() -> Unit) -> Unit) -> Unit,
) {
    Column {
        if (state.writeFailed && !state.writing) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Res.string.write_error.text(), Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                TextButton({ send(RetryReviewWrite) }) { Text(Res.string.retry.text()) }
            }
        }
        ReviewDeck(state, send, completed)
    }
}

@Composable
private fun ReviewDeck(
    state: ReviewState,
    send: (ReviewIntent) -> Unit,
    completed: @Composable (animateUndo: (() -> Unit) -> Unit) -> Unit,
) {
    val animation = remember { DeckMotion() }
    val animateUndo: (() -> Unit) -> Unit = { animation.undo(state, it) }
    val undo = { animateUndo { send(UndoReview) } }
    LaunchedEffect(animation.departure, animation.returning) { animation.animate() }
    val shown = animation.departure?.card ?: state
    val track = shown.track
    if (track == null) {
        if (shown.nextOffset == null && shown.history.isNotEmpty()) {
            completed(animateUndo)
        } else {
            EmptyDeck(shown, send, undo)
        }
        return
    }
    ActiveDeck(state, shown, animation, send, undo)
}

@Composable
private fun ActiveDeck(
    state: ReviewState,
    shown: ReviewState,
    animation: DeckMotion,
    send: (ReviewIntent) -> Unit,
    undo: () -> Unit,
) {
    val track = requireNotNull(shown.track)
    val haptics = LocalHapticFeedback.current
    val motion = animation.active
    var drag by remember(track) { mutableStateOf(Offset.Zero) }
    var pressed by remember(track) { mutableStateOf(false) }
    val latest by rememberUpdatedState(state)
    val applyAction by
        rememberUpdatedState<(ReviewIntent, Offset) -> Boolean> { intent, delta ->
            if (animation.active || latest.undoing || latest.writeFailed) {
                false
            } else {
                animation.apply(latest, intent, delta, drag, haptics).also { send(intent) }
            }
        }
    val hold by rememberUpdatedState {
        val enabled =
            !motion && !latest.undoing && !latest.writeFailed &&
                latest.settings.bindings.values.any {
                    it.enabled && latest.settings.available(it.action)
                }
        if (enabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            send(HoldCard)
        }
        enabled
    }
    ReviewDeckLayout(
        heading = { ReviewHeading(state) },
        deck = { compact ->
            val accessibilityActions = accessibilityActions(shown, hold, applyAction)
            Box(
                Modifier.fillMaxWidth()
                    .semantics { customActions = accessibilityActions }
                    .cardGestures(
                        track.id,
                        CardGestureCallbacks(
                            selecting = { latest.draft != null },
                            hold = { hold() },
                            onPressChanged = { pressed = it },
                            move = { drag = it },
                            swipe = { delta ->
                                latest.settings.nearest(delta.x, delta.y)?.let {
                                    val unit = delta / delta.getDistance()
                                    applyAction(SwipeCard(it, SwipeVector(unit.x, unit.y)), delta)
                                } ?: false
                            },
                        ),
                    )
            ) {
                ReviewCardLayers(shown, animation, pressed, compact) { drag }
            }
        },
        controls = { textAlign, available ->
            ReviewControls(
                shown,
                motion || state.undoing || state.writeFailed,
                textAlign,
                available,
                undo,
                { applyAction(ApplySelection, Offset(0f, -1f)) },
                { send(CancelSelection) },
            )
        },
    )
}

@Composable
private fun ReviewDeckLayout(
    heading: @Composable ColumnScope.() -> Unit,
    deck: @Composable (Boolean) -> Unit,
    controls: @Composable (TextAlign, Dp) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val centerDeck = maxWidth >= 600.dp
        if (maxWidth >= 500.dp && maxWidth > maxHeight) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                RemainingReviewSpace(
                    height = this@BoxWithConstraints.maxHeight - 32.dp,
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                    before = {
                        Column {
                            heading()
                            Spacer(Modifier.height(20.dp))
                        }
                    },
                ) { controls(TextAlign.Start, it) }
                Box(Modifier.weight(1.5f).zIndex(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    if (this@BoxWithConstraints.maxHeight < 380.dp) {
                        BoxWithConstraints(Modifier.fillMaxSize(.86f), contentAlignment = Alignment.Center) {
                            Box(Modifier.width(minOf(maxWidth, maxHeight * 1.9f))) { deck(true) }
                        }
                    } else {
                        LandscapeDeck(Modifier.fillMaxSize(.8f)) { deck(false) }
                    }
                }
            }
        } else {
            val columnWidth = minOf(maxWidth - 40.dp, 390.dp)
            val typography = MaterialTheme.typography
            val density = LocalDensity.current
            val caption =
                with(density) {
                    (
                        typography.headlineSmall.lineHeight.toDp() +
                            typography.bodyLarge.lineHeight.toDp()
                        ) * 2
                }
            val historyRow =
                with(density) {
                    typography.bodyMedium.lineHeight.toDp() + typography.bodySmall.lineHeight.toDp()
                } + 12.dp
            val headingHeight = with(density) { typography.headlineLarge.lineHeight.toDp() } + 24.dp
            val historyHeight = 60.dp + historyRow * 3
            val artworkHeight = maxHeight - headingHeight - historyHeight - caption - 85.dp
            val width = minOf(columnWidth, (artworkHeight * 1.04f + 20.dp).coerceAtLeast(150.dp))
            val deckHeight = (width - 20.dp) / 1.04f + caption + 33.dp
            val headingSpace = if (centerDeck) ((maxHeight - deckHeight) / 2 - 28.dp).coerceAtLeast(0.dp) else 0.dp
            RemainingReviewSpace(
                height = maxHeight - 24.dp,
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)
                    .wrapContentWidth().width(columnWidth),
                before = {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.fillMaxWidth().heightIn(min = headingSpace), content = heading)
                        Spacer(Modifier.height(16.dp))
                        Box(
                            Modifier.width(width).heightIn(min = deckHeight).zIndex(1f),
                            contentAlignment = if (centerDeck) Alignment.Center else Alignment.TopCenter,
                        ) { deck(false) }
                        Spacer(Modifier.height(12.dp))
                    }
                },
            ) { controls(TextAlign.Center, it) }
        }
    }
}

@Composable
private fun LandscapeDeck(modifier: Modifier, deck: @Composable () -> Unit) {
    Layout(content = deck, modifier = modifier) { measurables, constraints ->
        val stack = measurables.single()
        var low = 0
        var high = constraints.maxWidth
        // Include the real text and artwork height when fitting the stack into its column.
        while (low < high) {
            val width = (low + high + 1) / 2
            if (stack.minIntrinsicHeight(width) <= constraints.maxHeight) low = width else high = width - 1
        }
        val card = stack.measure(Constraints.fixedWidth(low))
        layout(constraints.maxWidth, constraints.maxHeight) {
            card.placeRelative((constraints.maxWidth - card.width) / 2, (constraints.maxHeight - card.height) / 2)
        }
    }
}

@Composable
private fun EmptyDeck(shown: ReviewState, send: (ReviewIntent) -> Unit, undo: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (shown.loadError == null && shown.nextOffset != null) {
            ShuffleLoadingCards()
            Spacer(Modifier.height(12.dp))
            if (shown.total > 0) {
                Text(Res.string.import_progress.text(shown.tracks.size.toString(), shown.total.toString()))
                LinearProgressIndicator(progress = { (shown.tracks.size.toFloat() / shown.total).coerceIn(0f, 1f) })
            } else {
                Text(Res.string.shuffling.text())
            }
        } else {
            Text(
                shown.loadError?.text() ?: Res.string.no_tracks.text(),
                textAlign = TextAlign.Center,
            )
            TextButton({ send(RetryLibrary) }) { Text(Res.string.refresh.text()) }
        }
        if (shown.history.isNotEmpty()) TextButton(undo) { Text(Res.string.undo.text()) }
    }
}

@Composable
private fun ReviewHeading(state: ReviewState) {
    val reviewed = state.history.size
    val total = state.total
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
        Text("$reviewed / $total", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(6.dp))
    ReviewProgress(reviewed, total)
}

@Composable
private fun ReviewControls(
    shown: ReviewState,
    motion: Boolean,
    textAlign: TextAlign,
    available: Dp,
    undo: () -> Unit,
    apply: () -> Unit,
    cancel: () -> Unit,
) {
    val draft = shown.draft
    val applyArrows =
        shown.settings.bindings
            .filterValues { it.enabled && it.action == SkipTrack }
            .keys
            .joinToString(" ") { gestureSymbol(it.ordinal) }
    RemainingReviewSpace(
        height = available,
        modifier = Modifier.fillMaxWidth(),
        before = {
            if (draft != null) {
                val hint = if (applyArrows.isEmpty()) {
                    Res.string.multi_button.text()
                } else {
                    Res.string.multi_apply.text(applyArrows)
                }
                Text(hint, Modifier.fillMaxWidth(), textAlign = textAlign, style = MaterialTheme.typography.bodyMedium)
            }
        },
        after = {
            if (draft != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (textAlign == TextAlign.Center) {
                        Arrangement.Center
                    } else {
                        Arrangement.Start
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (applyArrows.isEmpty()) {
                        Button(apply, enabled = draft.isNotEmpty()) { Text(Res.string.apply.text()) }
                    }
                    TextButton(cancel) { Text(Res.string.cancel.text()) }
                }
            }
        },
    ) { RecentGestures(shown, !motion && !shown.writing, undo, it) }
}

@Composable
private fun accessibilityActions(
    shown: ReviewState,
    hold: () -> Boolean,
    applyAction: (ReviewIntent, Offset) -> Boolean,
): List<CustomAccessibilityAction> {
    return buildList {
        if (shown.draft == null) {
            add(CustomAccessibilityAction(Res.string.choose_actions.text()) { hold() })
        }
        val enabled =
            shown.settings.bindings.filterValues {
                it.enabled && shown.settings.available(it.action)
            }
        enabled.forEach { (dir, binding) ->
            val label =
                if (shown.draft != null && binding.action == SkipTrack) {
                    Res.string.apply.text()
                } else {
                    shown.settings.label(binding.action).text()
                }
            add(
                CustomAccessibilityAction("${dir.title.text()} · $label") {
                    val exit = SwipeVector.forDirection(dir)
                    applyAction(SwipeCard(dir, exit), Offset(exit.x, exit.y))
                    true
                }
            )
        }
    }
}
