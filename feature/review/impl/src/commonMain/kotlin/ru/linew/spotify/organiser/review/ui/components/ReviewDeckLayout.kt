package ru.linew.spotify.organiser.review.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

@Composable
internal fun ReviewDeckLayout(
    heading: @Composable ColumnScope.() -> Unit,
    deck: @Composable (Boolean) -> Unit,
    controls: @Composable (Dp) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (maxWidth >= 500.dp && maxWidth > maxHeight) {
            HorizontalDeckLayout(maxHeight, heading, deck, controls)
        } else {
            VerticalDeckLayout(maxWidth, maxHeight, heading, deck, controls)
        }
    }
}

@Composable
private fun HorizontalDeckLayout(
    height: Dp,
    heading: @Composable ColumnScope.() -> Unit,
    deck: @Composable (Boolean) -> Unit,
    controls: @Composable (Dp) -> Unit,
) {
    Row(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        RemainingReviewSpace(
            height = height - 32.dp,
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            before = {
                Column {
                    heading()
                    Spacer(Modifier.height(20.dp))
                }
            },
        ) { controls(it) }
        Box(Modifier.weight(1.5f).zIndex(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            if (height < 380.dp) {
                BoxWithConstraints(Modifier.fillMaxSize(.86f), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(minOf(maxWidth, maxHeight * 1.9f))) { deck(true) }
                }
            } else {
                LandscapeDeck(Modifier.fillMaxSize(.8f)) { deck(false) }
            }
        }
    }
}

@Composable
private fun VerticalDeckLayout(
    maxWidth: Dp,
    maxHeight: Dp,
    heading: @Composable ColumnScope.() -> Unit,
    deck: @Composable (Boolean) -> Unit,
    controls: @Composable (Dp) -> Unit,
) {
    val centerDeck = maxWidth >= 600.dp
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
    ) { controls(it) }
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
