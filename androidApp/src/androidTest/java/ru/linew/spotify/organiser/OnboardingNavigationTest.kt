package ru.linew.spotify.organiser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.linew.spotify.organiser.feature.onboarding.ui.OnboardingScreen
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.next
import ru.linew.spotify.organiser.strings.story_gestures
import ru.linew.spotify.organiser.strings.story_intro
import ru.linew.spotify.organiser.strings.story_intro_body
import ru.linew.spotify.organiser.strings.story_library
import ru.linew.spotify.organiser.strings.story_sort
import ru.linew.spotify.organiser.strings.story_swipe

class OnboardingNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private fun label(key: StringResource) = runBlocking { getString(key) }

    @Test
    fun nextButtonWidthFollowsTheSwipeInBothDirections() {
        compose.setContent { OnboardingScreen {} }
        val next = compose.onNodeWithText(label(Res.string.next))
        val initial = next.getUnclippedBoundsInRoot()
        val screen = compose.onRoot()
        screen.performTouchInput {
            down(percentOffset(0.85f, 0.42f))
            moveTo(percentOffset(0.60f, 0.42f))
        }
        val partial = next.getUnclippedBoundsInRoot()
        screen.performTouchInput { moveTo(percentOffset(0.25f, 0.42f)) }
        val further = next.getUnclippedBoundsInRoot()
        assertTrue(initial.left < partial.left && partial.left < further.left)
        assertEquals(initial.right, further.right)

        screen.performTouchInput { moveTo(percentOffset(0.65f, 0.42f)) }
        assertTrue(next.getUnclippedBoundsInRoot().left < further.left)
        screen.performTouchInput {
            moveTo(percentOffset(0.85f, 0.42f))
            up()
        }
        assertEquals(initial, next.getUnclippedBoundsInRoot())
    }

    @Test
    fun tapsSwipesAndButtonsNavigateOneStoryAtATime() {
        var completions = 0
        compose.setContent { OnboardingScreen { completions++ } }

        fun tapSide(x: Float) {
            compose.onRoot().performTouchInput { click(percentOffset(x, 0.42f)) }
        }

        fun expectTitle(title: StringResource) {
            compose.onNodeWithText(label(title)).assertIsDisplayed()
        }

        expectTitle(Res.string.story_intro)
        compose.onNodeWithText(label(Res.string.story_intro_body)).assertIsDisplayed()
        tapSide(0.15f)
        expectTitle(Res.string.story_intro)
        tapSide(0.85f)
        expectTitle(Res.string.story_library)
        tapSide(0.15f)
        expectTitle(Res.string.story_intro)

        // The left part of this full-width button must still move forward.
        compose.onNodeWithText(label(Res.string.next)).performTouchInput { click(percentOffset(0.2f, 0.5f)) }
        expectTitle(Res.string.story_library)
        tapSide(0.85f)
        expectTitle(Res.string.story_swipe)
        compose.onRoot().performTouchInput {
            swipe(percentOffset(0.85f, 0.42f), percentOffset(0.15f, 0.42f))
        }
        expectTitle(Res.string.story_sort)
        tapSide(0.85f)
        expectTitle(Res.string.story_gestures)
        compose.runOnIdle { assertEquals(0, completions) }
        tapSide(0.85f)
        compose.runOnIdle { assertEquals(1, completions) }
    }
}
