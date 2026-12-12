package ru.linew.spotify.organiser.feature.onboarding.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.back
import ru.linew.spotify.organiser.strings.next
import ru.linew.spotify.organiser.strings.story_gestures
import ru.linew.spotify.organiser.strings.story_gestures_body
import ru.linew.spotify.organiser.strings.story_intro
import ru.linew.spotify.organiser.strings.story_intro_body
import ru.linew.spotify.organiser.strings.story_library
import ru.linew.spotify.organiser.strings.story_library_body
import ru.linew.spotify.organiser.strings.story_sort
import ru.linew.spotify.organiser.strings.story_sort_body
import ru.linew.spotify.organiser.strings.story_swipe
import ru.linew.spotify.organiser.strings.story_swipe_body
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.strings.to_login
import ru.linew.spotify.organiser.ui.icons.StoryIcon
import ru.linew.spotify.organiser.ui.icons.StorySymbol
import kotlin.math.abs
import kotlin.math.roundToInt

private data class Story(
    val title: org.jetbrains.compose.resources.StringResource,
    val description: org.jetbrains.compose.resources.StringResource,
    val accent: Color,
    val icon: StorySymbol,
)

@Suppress("MagicNumber") // Each story owns its accent color.
private val stories =
    listOf(
        Story(
            Res.string.story_intro,
            Res.string.story_intro_body,
            Color(0xFF91E4D4),
            StorySymbol.Shuffle,
        ),
        Story(
            Res.string.story_library,
            Res.string.story_library_body,
            Color(0xFFA8F3AF),
            StorySymbol.Library,
        ),
        Story(
            Res.string.story_swipe,
            Res.string.story_swipe_body,
            Color(0xFFFFB299),
            StorySymbol.Swipe,
        ),
        Story(
            Res.string.story_sort,
            Res.string.story_sort_body,
            Color(0xFFB9C7FF),
            StorySymbol.Playlist,
        ),
        Story(
            Res.string.story_gestures,
            Res.string.story_gestures_body,
            Color(0xFFFFDA8F),
            StorySymbol.Gestures,
        ),
    )

@Composable
fun OnboardingScreen(
    initialPage: Int = 0,
    onPageSettled: (Int) -> Unit = {},
    onFinish: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = initialPage) { stories.size }
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val accent = stories[page].accent
    val breath = rememberStoryBreath()

    androidx.compose.runtime.LaunchedEffect(pager.settledPage) { onPageSettled(pager.settledPage) }

    fun previous() {
        if (!pager.isScrollInProgress && pager.currentPage > 0) {
            scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
        }
    }

    fun next() {
        if (pager.isScrollInProgress) return
        if (pager.currentPage == stories.lastIndex) {
            onFinish()
        } else {
            scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .storyBackground(accent, breath)
            .safeDrawingPadding()
            .pointerInput(pager, onFinish) {
                detectTapGestures { tap -> if (tap.x < size.width / 2f) previous() else next() }
            }
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StoryProgress(page, accent)
        StoryPager(pager, breath, Modifier.weight(1f).fillMaxWidth())
        StoryControls(pager, accent, ::previous, ::next)
    }
}

@Composable
private fun rememberStoryBreath(): State<Float> {
    val motion = rememberInfiniteTransition(label = StoryAnimation.MOTION)

    return motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = StoryAnimation.BREATH,
    )
}

@Composable
private fun Modifier.storyBackground(accent: Color, breath: State<Float>): Modifier {
    val glowColor = animateColorAsState(accent, tween(350), label = StoryAnimation.TINT)

    return background(MaterialTheme.colorScheme.surface).drawWithCache {
        val origin = Offset(size.width * 0.5f, size.height * 0.4f)
        val radius = size.minDimension * 0.77f
        val tint = glowColor.value
        val halo =
            Brush.radialGradient(
                listOf(tint.copy(alpha = 0.20f), tint.copy(alpha = 0f)),
                origin,
                radius,
            )
        onDrawBehind {
            val amount = breath.value
            scale(0.94f + 0.12f * amount, pivot = origin) {
                drawCircle(halo, radius, origin, alpha = 0.68f + 0.25f * amount)
            }
        }
    }
}

@Composable
private fun StoryProgress(page: Int, accent: Color) {
    val colors = MaterialTheme.colorScheme
    val activeIndicator = lerp(accent, colors.onSurface, 0.42f)

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).semantics {
            progressBarRangeInfo =
                ProgressBarRangeInfo(
                    (page + 1).toFloat(),
                    1f..stories.size.toFloat(),
                    stories.size - 2,
                )
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        stories.forEachIndexed { index, _ ->
            Spacer(
                Modifier.weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (index <= page) activeIndicator else colors.outlineVariant)
            )
        }
    }
}

@Composable
private fun StoryControls(pager: PagerState, accent: Color, previous: () -> Unit, next: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val backReveal by
        remember(pager) {
            derivedStateOf {
                (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
            }
        }
    val showBack by remember(pager) { derivedStateOf { backReveal > 0f } }

    Row(
        Modifier.padding(horizontal = 24.dp).widthIn(max = 540.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            TextButton(
                onClick = previous,
                modifier =
                Modifier.clipToBounds()
                    .layout { measurable, constraints ->
                        val button = measurable.measure(constraints)
                        val width = (button.width * backReveal).roundToInt()
                        layout(width, button.height) { button.placeRelative(0, 0) }
                    }
                    .graphicsLayer { alpha = backReveal }
                    .padding(end = 12.dp),
            ) {
                Text(Res.string.back.text(), color = colors.onSurface)
            }
        }
        Button(
            onClick = next,
            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
            colors =
            ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = Color(0xFF132019),
            ),
        ) {
            Text(
                if (pager.currentPage == stories.lastIndex) {
                    Res.string.to_login.text()
                } else {
                    Res.string.next.text()
                },
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StoryPager(pager: PagerState, breath: State<Float>, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val crossfade = maxWidth >= 600.dp
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        HorizontalPager(
            state = pager,
            modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 540.dp).fillMaxSize(),
            beyondViewportPageCount = if (crossfade) 1 else 0,
        ) { index ->
            val transition = if (crossfade) {
                Modifier.graphicsLayer {
                    // Cancel the pager's placement so both stories dissolve at the same position.
                    val distance = pager.getOffsetDistanceInPages(index)
                    translationX = (if (rtl) distance else -distance) * size.width
                    alpha = (1f - abs(distance)).coerceIn(0f, 1f)
                }
            } else {
                Modifier
            }
            StoryPage(stories[index], breath, transition)
        }
    }
}

@Composable
private fun StoryPage(story: Story, breath: State<Float>, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= 440.dp && maxHeight < 260.dp) {
            val iconHeight = maxHeight.coerceAtMost(170.dp)
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth(.30f).height(iconHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    StoryIcon(story.icon, story.accent, breath)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    StoryText(story)
                }
            }
        } else {
            val illustrationHeight = (maxHeight * 0.48f).coerceIn(96.dp, 290.dp)
            Column(
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.fillMaxWidth().height(illustrationHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    StoryIcon(story.icon, story.accent, breath)
                }
                Spacer(Modifier.height(28.dp))
                StoryText(story)
            }
        }
    }
}

@Composable
private fun StoryText(story: Story) {
    Text(
        story.title.text(),
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        story.description.text(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 18.sp,
        lineHeight = 26.sp,
    )
}

private object StoryAnimation {
    const val TINT = "Story tint"
    const val MOTION = "Story motion"
    const val BREATH = "Breathing"
}
