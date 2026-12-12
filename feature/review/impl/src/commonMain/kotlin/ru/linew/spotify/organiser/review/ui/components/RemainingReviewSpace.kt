package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/** Gives the middle content the viewport space left by its measured neighbors. */
@Composable
internal fun RemainingReviewSpace(
    height: Dp,
    modifier: Modifier = Modifier,
    before: @Composable () -> Unit,
    after: @Composable () -> Unit = {},
    middle: @Composable (Dp) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val natural = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val top = subcompose(Slot.Before) { Box { before() } }.single().measure(natural)
        val bottom = subcompose(Slot.After) { Box { after() } }.single().measure(natural)
        val space = (height.roundToPx() - top.height - bottom.height).coerceAtLeast(0).toDp()
        val content = subcompose(Slot.Middle) { Box { middle(space) } }.single().measure(natural)
        layout(maxOf(top.width, content.width, bottom.width), top.height + content.height + bottom.height) {
            top.placeRelative(0, 0, zIndex = 1f)
            content.placeRelative(0, top.height)
            bottom.placeRelative(0, top.height + content.height)
        }
    }
}

private enum class Slot { Before, Middle, After }
