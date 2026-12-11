package ru.linew.spotify.organiser

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LibraryLoadException
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.domain.exampleTracks
import ru.linew.spotify.organiser.reviewcore.domain.label
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture
import ru.linew.spotify.organiser.strings.LiteralText
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.added_count
import ru.linew.spotify.organiser.strings.apply
import ru.linew.spotify.organiser.strings.back
import ru.linew.spotify.organiser.strings.complete
import ru.linew.spotify.organiser.strings.create
import ru.linew.spotify.organiser.strings.gestures
import ru.linew.spotify.organiser.strings.guide
import ru.linew.spotify.organiser.strings.menu
import ru.linew.spotify.organiser.strings.multi_apply
import ru.linew.spotify.organiser.strings.name
import ru.linew.spotify.organiser.strings.no_gestures
import ru.linew.spotify.organiser.strings.no_tracks
import ru.linew.spotify.organiser.strings.north
import ru.linew.spotify.organiser.strings.pick_playlist
import ru.linew.spotify.organiser.strings.playlist
import ru.linew.spotify.organiser.strings.playlists
import ru.linew.spotify.organiser.strings.refresh
import ru.linew.spotify.organiser.strings.review
import ru.linew.spotify.organiser.strings.search_playlists
import ru.linew.spotify.organiser.strings.undo
import ru.linew.spotify.organiser.strings.undo_last
import ru.linew.spotify.organiser.ui.ReviewHome
import ru.linew.spotify.organiser.ui.SignedInReview

class ReviewNavigationTest {
    @get:Rule val compose = createComposeRule()
    private var saved: String? = null
    private val preferences = LocalReviewSettings({ saved }, { saved = it })
    private val store = ReviewStore(preferences, initialTracks = exampleTracks)

    private fun label(key: org.jetbrains.compose.resources.StringResource, vararg args: String): String =
        kotlinx.coroutines.runBlocking { org.jetbrains.compose.resources.getString(key, *args) }

    private fun openApp() = compose.setContent {
        ReviewHome(store)
    }

    private fun openMenu(item: String) {
        compose.onNodeWithContentDescription(label(Res.string.menu)).performClick()
        compose.onNode(hasText(item) and hasClickAction()).performClick()
    }

    private fun card() = compose.onNode(
        SemanticsMatcher.keyIsDefined(
            androidx.compose.ui.semantics.SemanticsActions.CustomActions
        )
    )

    private fun holdCard() {
        card().performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(520)
        card().performTouchInput { up() }
    }

    @Test fun swipeRevealsTheNextCoverBeforeTheFrontCardLeaves() {
        openApp()
        compose.onNodeWithText("Frank Sinatra · 3:30 · Джаз").assertIsDisplayed()
        card().performTouchInput {
            down(percentOffset(.12f, .46f))
            moveTo(percentOffset(.90f, .46f), 100)
        }

        // The left side of the Nina Simone sleeve is lavender. It must be visible
        // while the pointer is still down, including with the rear blur applied.
        compose.waitUntil(5_000) {
            val pixels = card().captureToImage().toPixelMap()
            (2..20).count { row ->
                val color = pixels[pixels.width / 8, pixels.height * row / 32]
                color.blue > .89f && color.red in .65f..0.82f && color.green in .64f..0.82f
            } >= 5
        }
        compose.runOnIdle { assertTrue(store.state.value.history.isEmpty()) }
        card().performTouchInput { up() }
        compose.onNodeWithText("Nina Simone · 2:54 · Соул").assertIsDisplayed()
    }

    @Test fun cardFollowsDragWhileCueWaitsForItsThreshold() {
        openApp()
        compose.onNodeWithText("0 / 2").assertIsDisplayed()
        val title = compose.onNodeWithText("Mood Indigo")
        val resting = title.getUnclippedBoundsInRoot()
        card().performTouchInput {
            down(center)
            moveBy(Offset(4.dp.toPx(), 0f))
        }
        assertTrue(title.getUnclippedBoundsInRoot().left > resting.left)
        compose.onNodeWithText("→ В дороге").assertDoesNotExist()
        card().performTouchInput { moveBy(Offset(31.dp.toPx(), 0f)) }
        compose.onNodeWithText("→ В дороге").assertIsDisplayed()
        card().performTouchInput { moveBy(Offset(-15.dp.toPx(), 0f)) }
        compose.onNodeWithText("→ В дороге").assertDoesNotExist()
        card().performTouchInput { up() }
        compose.onNodeWithText("0 / 2").assertIsDisplayed()
        assertEquals(resting, title.getUnclippedBoundsInRoot())
        card().performTouchInput { swipe(center, percentOffset(.85f, .5f)) }
        compose.onNodeWithText("1 / 2").assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.undo)).performClick()
        compose.onNodeWithText("0 / 2").assertIsDisplayed()
    }

    @Test fun heldDragShowsSectorGuideAfterTheDelayAndStillCommitsOnRelease() {
        openApp()
        compose.mainClock.autoAdvance = false
        card().performTouchInput {
            down(center)
            moveBy(Offset(72.dp.toPx(), 0f))
        }
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithContentDescription(label(Res.string.guide)).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithContentDescription(label(Res.string.guide)).assertIsDisplayed()
        card().performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.onNodeWithContentDescription(label(Res.string.guide)).assertDoesNotExist()
        compose.onNodeWithText("1 / 2").assertIsDisplayed()
    }

    @Test fun diagonalSwipeMovesTheChipAwayFromTheEdgeAndUndoKeepsItsDirection() {
        openApp()
        val resting = card().getUnclippedBoundsInRoot().let { (it.left + it.right) / 2 }
        card().performTouchInput {
            down(center)
            moveBy(Offset(-70.dp.toPx(), -70.dp.toPx()))
        }
        val chip = compose.onNodeWithText("↖ Утро")
        chip.assertIsDisplayed()
        assertTrue(chip.getUnclippedBoundsInRoot().let { (it.left + it.right) / 2 } > resting)
        card().performTouchInput { up() }
        compose.onNodeWithText("1 / 2").assertIsDisplayed()
        compose.runOnIdle {
            val exit = store.state.value.history.single().exit
            assertTrue(exit.x < 0 && exit.y < 0)
        }
        compose.onNodeWithText(label(Res.string.undo)).performClick()
        compose.onNodeWithText("Mood Indigo").assertIsDisplayed()
        compose.onNodeWithText("0 / 2").assertIsDisplayed()
    }

    @Test fun signedInDeckLoadsTheLibraryAfterAnEmptyResponseAndARecoverableError() {
        var requests = 0
        val live = ReviewStore(
            preferences,
            LikedTracksRepository { offset ->
                assertEquals(0, offset)
                when (++requests) {
                    1 -> TrackPage(emptyList(), 0, null)
                    2 -> throw LibraryLoadException(LiteralText("Не удалось получить треки"))
                    else -> TrackPage(listOf(Track("Library song", "Artist", "4:05", id = "spotify-id")), 1, null)
                }
            }
        )
        compose.setContent { SignedInReview(live) }
        compose.onNodeWithText(label(Res.string.no_tracks)).assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.refresh)).performClick()
        compose.onNodeWithText("Не удалось получить треки").assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.refresh)).performClick()
        compose.onNodeWithText("Library song").assertIsDisplayed()
        compose.onNodeWithText("0 / 1").assertIsDisplayed()
        card().performTouchInput { swipe(center, percentOffset(.85f, .5f)) }
        compose.onNodeWithText(label(Res.string.complete)).assertIsDisplayed()
    }

    @Test fun holdSelectApplyAndUndoRestoreTheWholeCard() {
        openApp()
        holdCard()
        compose.onNodeWithText(label(Res.string.multi_apply, "↑")).assertIsDisplayed()
        card().performTouchInput {
            down(center)
            moveTo(center + Offset(width * .35f, 0f), 100)
            moveTo(center, 100)
            moveTo(center + Offset(0f, height * .35f), 100)
            up()
        }
        compose.runOnIdle { assertEquals(setOf(LocalPlaylist("В дороге"), RemoveLike), store.state.value.draft) }
        card().performTouchInput { swipe(center, percentOffset(.5f, .12f)) }
        compose.onNodeWithText("Feeling Good").assertIsDisplayed()
        openMenu(label(Res.string.playlists))
        compose.onNodeWithText(label(Res.string.added_count, "→", "1")).assertIsDisplayed()
        openMenu(label(Res.string.review))
        card().performTouchInput { swipe(center, percentOffset(.15f, .15f)) }
        compose.onNodeWithText(label(Res.string.complete)).assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.undo_last)).performClick()
        compose.onNodeWithText(label(Res.string.undo)).performClick()
        compose.onNodeWithText("Mood Indigo").assertIsDisplayed()
        compose.runOnIdle { assertTrue(store.state.value.history.isEmpty()) }
    }

    @Test fun newPlaylistCanReplaceSkipAndSurvivesReload() {
        openApp()
        openMenu(label(Res.string.playlists))
        compose.onNodeWithText(label(Res.string.create)).performClick()
        compose.onNodeWithText(label(Res.string.name)).performTextInput("Soul")
        compose.onNode(hasText(label(Res.string.create)) and hasAnyAncestor(isDialog())).performClick()
        openMenu(label(Res.string.gestures))
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(label(Res.string.north)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(label(Res.string.north)).performClick()
        compose.onNodeWithContentDescription(label(Res.string.back)).assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.playlist)).performClick()
        compose.onNodeWithText(label(Res.string.pick_playlist)).assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.search_playlists)).performTextInput("oUl")
        compose.onNodeWithText("Soul").performClick()
        compose.runOnIdle {
            assertEquals(
                LocalPlaylist("Soul"),
                preferences.load().bindings.getValue(Direction.North).action
            )
        }
        openMenu(label(Res.string.review))
        holdCard()
        compose.onNodeWithText(label(Res.string.apply)).assertIsNotEnabled()
        card().performTouchInput { swipe(center, percentOffset(.5f, .1f)) }
        compose.onNodeWithText(label(Res.string.apply)).performClick()
        compose.onNodeWithText("Feeling Good").assertIsDisplayed()
    }

    @Test fun disabledDiagonalsResolveClockwiseAndAllDisabledPreservesTheCard() {
        val state = store.state.value.settings
        assertEquals(Direction.South, state.nearest(1f, 1f))
        assertEquals(Direction.West, state.nearest(-1f, 1f))
        val wrap = state.copy(
            bindings = state.bindings.mapValues { (direction, binding) ->
                binding.copy(enabled = direction == Direction.NorthWest || direction == Direction.NorthEast)
            }
        )
        assertEquals(Direction.NorthEast, wrap.nearest(0f, -1f))
        for ((direction, binding) in state.bindings) if (binding.enabled) store.dispatch(ToggleGesture(direction))
        openApp()
        card().performTouchInput {
            down(center)
            moveBy(Offset(0f, -65.dp.toPx()))
        }
        compose.onNodeWithText(label(Res.string.no_gestures)).assertIsDisplayed()
        card().performTouchInput { up() }
        compose.onNodeWithText("Mood Indigo").assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.no_gestures)).assertDoesNotExist()
    }
}
