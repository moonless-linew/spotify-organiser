package ru.linew.spotify.organiser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.linew.spotify.organiser.fixtures.ReviewFixtures
import ru.linew.spotify.organiser.fixtures.ReviewFixtures.exampleTracks
import ru.linew.spotify.organiser.navigation.ReviewHome
import ru.linew.spotify.organiser.navigation.SignedInReview
import ru.linew.spotify.organiser.review.presentation.ReviewUiMapper
import ru.linew.spotify.organiser.review.presentation.ReviewUiState
import ru.linew.spotify.organiser.review.ui.ReviewScreen
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LibraryLoadException
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackConfirmed
import ru.linew.spotify.organiser.reviewcore.domain.PlaybackStatus
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.CardDeck
import ru.linew.spotify.organiser.reviewcore.presentation.DefaultReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.LibraryLoad
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.ToggleGesture
import ru.linew.spotify.organiser.strings.LiteralText
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.added_count
import ru.linew.spotify.organiser.strings.apply
import ru.linew.spotify.organiser.strings.cancel
import ru.linew.spotify.organiser.strings.complete
import ru.linew.spotify.organiser.strings.confirm_reset
import ru.linew.spotify.organiser.strings.create
import ru.linew.spotify.organiser.strings.gestures
import ru.linew.spotify.organiser.strings.guide
import ru.linew.spotify.organiser.strings.history
import ru.linew.spotify.organiser.strings.import_progress
import ru.linew.spotify.organiser.strings.menu
import ru.linew.spotify.organiser.strings.name
import ru.linew.spotify.organiser.strings.new_playlist
import ru.linew.spotify.organiser.strings.no_gestures
import ru.linew.spotify.organiser.strings.no_tracks
import ru.linew.spotify.organiser.strings.north
import ru.linew.spotify.organiser.strings.open_track
import ru.linew.spotify.organiser.strings.pause_connect
import ru.linew.spotify.organiser.strings.pick_playlist
import ru.linew.spotify.organiser.strings.play_connect
import ru.linew.spotify.organiser.strings.playlist
import ru.linew.spotify.organiser.strings.playlists
import ru.linew.spotify.organiser.strings.progress
import ru.linew.spotify.organiser.strings.refresh
import ru.linew.spotify.organiser.strings.reset_history
import ru.linew.spotify.organiser.strings.review
import ru.linew.spotify.organiser.strings.save
import ru.linew.spotify.organiser.strings.search_playlists
import ru.linew.spotify.organiser.strings.settings
import ru.linew.spotify.organiser.strings.sign_out
import ru.linew.spotify.organiser.strings.undo
import ru.linew.spotify.organiser.strings.undo_last
import kotlin.math.roundToInt

class ReviewNavigationTest {
    private companion object {
        const val SHORT_TITLE = "Rain"
        const val LIBRARY_ERROR = "Could not load tracks"
        const val FIRST_DETAILS = "Frank Sinatra · 3:30 · Jazz"
        const val NEXT_DETAILS = "Nina Simone · 2:54 · Soul"
    }

    @get:Rule val compose = createComposeRule()
    private var saved: String? = null
    private val preferences = LocalReviewSettings({ saved }, { saved = it }).apply {
        save(ReviewFixtures.settings)
    }
    private val store = DefaultReviewStore(preferences, initialTracks = exampleTracks)

    private fun label(key: org.jetbrains.compose.resources.StringResource, vararg args: String): String =
        runBlocking { org.jetbrains.compose.resources.getString(key, *args) }

    private fun uiState(review: ReviewState) = ReviewUiState(deck = ReviewUiMapper.deck(review))

    private fun openApp() = compose.setContent {
        ReviewHome(store)
    }

    private fun openMenu(item: String) {
        compose.onNodeWithContentDescription(label(Res.string.menu)).performClick()
        compose.onNode(hasText(item) and hasClickAction()).performScrollTo().assertIsDisplayed().performClick()
    }

    private fun card() = compose.onNode(
        SemanticsMatcher.keyIsDefined(
            androidx.compose.ui.semantics.SemanticsActions.CustomActions
        )
    )

    private fun holdCard() {
        card().performTouchInput { down(percentOffset(.5f, .75f)) }
        compose.mainClock.advanceTimeBy(520)
        card().performTouchInput { up() }
    }

    @Test fun wideReviewCentersDeckInPortraitAndLandscape() {
        val portrait = DpSize(834.dp, 1100.dp)
        val landscape = DpSize(1194.dp, 760.dp)
        val viewport = mutableStateOf(portrait)
        val state = store.state.value
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(viewport.value)) {
                Box(Modifier.fillMaxSize().testTag("review-viewport")) {
                    ReviewScreen(uiState(state), {}) {}
                }
            }
        }
        for (size in listOf(portrait, landscape, DpSize(1500.dp, 560.dp))) {
            compose.runOnIdle { viewport.value = size }
            val area = compose.onNodeWithTag("review-viewport").fetchSemanticsNode().boundsInRoot
            val stack = card().fetchSemanticsNode().boundsInRoot
            assertEquals("Vertical center at $size", area.center.y, stack.center.y, 2f)
            if (size.width > size.height) {
                val pxPerDp = area.width / size.width.value
                val usableHeight = area.height * .8f
                val columnWidth = (area.width - 64 * pxPerDp) * .6f
                val usableWidth = columnWidth * .8f
                val columnCenter = area.right - 20 * pxPerDp - columnWidth / 2
                assertEquals("Horizontal center at $size", columnCenter, stack.center.x, 2f)
                assertTrue(stack.width <= usableWidth + 2 && stack.height <= usableHeight + 2)
                assertTrue(stack.width >= usableWidth - 2 || stack.height >= usableHeight - 2)
            }
        }
    }

    @Test fun playbackControlsAlignWithTheArtworkInBothPhoneOrientations() {
        val portrait = DpSize(400.dp, 800.dp)
        val landscape = DpSize(800.dp, 278.dp)
        val viewport = mutableStateOf(portrait)
        val track = exampleTracks.first()
        val state = store.state.value.copy(deck = CardDeck(listOf(track)))
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(viewport.value)) {
                ReviewScreen(uiState(state), {}) {}
            }
        }
        for (size in listOf(portrait, landscape)) {
            compose.runOnIdle { viewport.value = size }
            val artwork = compose.onNodeWithTag("album-cover-${track.id}").fetchSemanticsNode()
            val link = compose.onNodeWithContentDescription(label(Res.string.open_track)).fetchSemanticsNode()
            val play = compose.onNodeWithContentDescription(label(Res.string.play_connect)).fetchSemanticsNode()
            assertEquals(artwork.boundsInRoot.center.x, play.boundsInRoot.center.x, 1f)
            assertEquals(artwork.boundsInRoot.center.y, play.boundsInRoot.center.y, 1f)
            val inset = with(artwork.layoutInfo.density) { 8.dp.roundToPx().toFloat() }
            assertEquals("Left inset at $size", inset, link.boundsInRoot.left - artwork.boundsInRoot.left, 1f)
            assertEquals("Top inset at $size", inset, link.boundsInRoot.top - artwork.boundsInRoot.top, 1f)
        }
    }

    @Test fun shortPhoneLandscapeKeepsTheCoverAndTitleSideBySide() {
        val state = store.state.value.copy(deck = CardDeck(listOf(exampleTracks.first().copy(title = SHORT_TITLE))))
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(800.dp, 278.dp))) {
                Box(Modifier.fillMaxSize().testTag("review-viewport")) { ReviewScreen(uiState(state), {}) {} }
            }
        }
        val area = compose.onNodeWithTag("review-viewport").fetchSemanticsNode().boundsInRoot
        val stack = card().fetchSemanticsNode().boundsInRoot
        val title = compose.onNodeWithText(SHORT_TITLE).fetchSemanticsNode().boundsInRoot
        assertTrue(stack.width > stack.height)
        assertTrue(stack.width > area.width * .35f)
        assertTrue(title.left > stack.left + stack.width * .4f)
        assertEquals(area.center.y, stack.center.y, 2f)
    }

    @Test fun historyShowsMoreCompleteActionsWhenHeightIncreases() {
        val viewport = mutableStateOf(DpSize(1194.dp, 440.dp))
        val tracks = List(41) { index ->
            exampleTracks.first().copy(
                id = "track-$index",
                artist = "Artist, Jr., Guest",
                firstArtist = if (index == 39) "Artist, Jr." else "Other",
                title = if (index == 40) "Active" else "History track $index"
            )
        }
        val decision = ReviewedCard(mapOf(SkipTrack to Direction.North), SwipeVector.up)
        val state = store.state.value.copy(deck = CardDeck(tracks, List(40) { decision }))
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(viewport.value)) {
                Box(Modifier.fillMaxSize().testTag("review-viewport")) { ReviewScreen(uiState(state), {}) {} }
            }
        }
        fun visibleRows(): Int {
            val area = compose.onNodeWithTag("review-viewport").fetchSemanticsNode().boundsInRoot
            val rows = compose.onAllNodesWithText("History track ", substring = true).fetchSemanticsNodes()
                .filter { it.boundsInRoot.height > 0f }
            assertTrue(rows.all { it.boundsInRoot.bottom <= area.bottom })
            compose.onNodeWithText("History track 39").assertIsDisplayed()
            return rows.size
        }
        val short = visibleRows()
        compose.onNodeWithText("Artist, Jr. · ", substring = true).assertIsDisplayed()
        compose.runOnIdle { viewport.value = DpSize(1194.dp, 820.dp) }
        val tall = visibleRows()
        assertTrue("Expected more history rows in taller window: $short vs $tall", tall > short && tall > 3)
    }

    @Test fun swipeRevealsTheNextCoverBeforeTheFrontCardLeaves() {
        openApp()
        compose.onNodeWithText(FIRST_DETAILS).assertIsDisplayed()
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
        compose.runOnIdle { assertTrue(store.state.value.deck.history.isEmpty()) }
        card().performTouchInput { up() }
        compose.onNodeWithText(NEXT_DETAILS).assertIsDisplayed()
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
        compose.onNodeWithText(ReviewFixtures.DRIVING).assertDoesNotExist()
        card().performTouchInput { moveBy(Offset(42.dp.toPx(), 0f)) }
        compose.onNodeWithText(ReviewFixtures.DRIVING).assertDoesNotExist()
        card().performTouchInput { moveBy(Offset(4.dp.toPx(), 0f)) }
        compose.onNodeWithText(ReviewFixtures.DRIVING).assertIsDisplayed()
        card().performTouchInput { moveBy(Offset(-15.dp.toPx(), 0f)) }
        compose.onNodeWithText(ReviewFixtures.DRIVING).assertDoesNotExist()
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
        compose.mainClock.advanceTimeBy(800)
        compose.onNodeWithContentDescription(label(Res.string.guide)).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithContentDescription(label(Res.string.guide)).assertIsDisplayed()
        card().performTouchInput { moveTo(center) }
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithContentDescription(label(Res.string.guide)).assertIsDisplayed()
        card().performTouchInput {
            moveBy(Offset(72.dp.toPx(), 0f))
            up()
        }
        compose.mainClock.autoAdvance = true
        compose.onNodeWithContentDescription(label(Res.string.guide)).assertDoesNotExist()
        compose.onNodeWithText("1 / 2").assertIsDisplayed()
    }

    @Test fun diagonalSwipeMovesTheChipAwayFromTheEdgeAndUndoKeepsItsDirection() {
        runBlocking { store.dispatch(ToggleGesture(Direction.NorthWest)) }
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(390.dp, 844.dp))) {
                ReviewHome(store)
            }
        }
        val resting = card().getUnclippedBoundsInRoot().let { (it.left + it.right) / 2 }
        card().performTouchInput {
            down(center)
            moveBy(Offset(-70.dp.toPx(), -70.dp.toPx()))
        }
        val chip = compose.onNodeWithText(ReviewFixtures.MORNING)
        chip.assertIsDisplayed()
        compose.mainClock.advanceTimeBy(160)
        val chipCenter = chip.getUnclippedBoundsInRoot().let { (it.left + it.right) / 2 }
        assertTrue("Chip center $chipCenter should move right of $resting", chipCenter > resting)
        card().performTouchInput { up() }
        compose.onNodeWithText("1 / 2").assertIsDisplayed()
        compose.runOnIdle {
            val exit = store.state.value.deck.history.single().exit
            assertTrue(exit.x < 0 && exit.y < 0)
        }
        compose.onNodeWithText(label(Res.string.undo)).performClick()
        compose.onNodeWithText("Mood Indigo").assertIsDisplayed()
        compose.onNodeWithText("0 / 2").assertIsDisplayed()
    }

    @Test fun importCounterCatchesUpToEachBatchAndWaveMatchesItsCaption() {
        val state = store.state.value
        val tracks = mutableStateOf(emptyList<Track>())
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val loading = state.copy(deck = CardDeck(tracks.value, total = 60), library = LibraryLoad(50))
            ReviewScreen(uiState(loading), {}) {}
        }
        compose.runOnIdle { tracks.value = List(50) { exampleTracks.first().copy(id = "id-$it") } }
        compose.mainClock.advanceTimeBy(128)
        val wave = compose.onNodeWithContentDescription(label(Res.string.progress))
        fun displayedCount(): Int {
            val progress = wave.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
            return (progress.current * 60).roundToInt()
        }
        val count = displayedCount()
        assertTrue(count in 1 until 50)
        compose.mainClock.advanceTimeByFrame()
        assertTrue(displayedCount() > count)
        compose.mainClock.advanceTimeBy(180)
        assertEquals(50, displayedCount())
        val caption = compose.onNodeWithText(label(Res.string.import_progress, "50", "60"))
        val bounds = caption.fetchSemanticsNode().boundsInRoot
        val waveBounds = wave.fetchSemanticsNode().boundsInRoot
        assertEquals(bounds.left, waveBounds.left, 1f)
        assertEquals(bounds.right, waveBounds.right, 1f)
    }

    @Test fun importShowsProgressUntilTheLastPageArrives() {
        val lastPage = CompletableDeferred<TrackPage>()
        val library = LikedTracksRepository { offset ->
            if (offset == 0) TrackPage(exampleTracks.take(1), 2, 1) else lastPage.await()
        }
        val live = DefaultReviewStore(preferences, library)
        compose.setContent { SignedInReview(live) }
        compose.onNodeWithText(label(Res.string.import_progress, "1", "2")).assertIsDisplayed()
        card().assertDoesNotExist()
        lastPage.complete(TrackPage(exampleTracks.takeLast(1), 2, null))
        compose.onNodeWithText("0 / 2").assertIsDisplayed()
        card().assertIsDisplayed()
    }

    @Test fun signedInDeckLoadsTheLibraryAfterAnEmptyResponseAndARecoverableError() {
        var requests = 0
        val live = DefaultReviewStore(
            preferences,
            LikedTracksRepository { offset ->
                assertEquals(0, offset)
                when (++requests) {
                    1 -> TrackPage(emptyList(), 0, null)
                    2 -> throw LibraryLoadException(LiteralText(LIBRARY_ERROR))
                    else -> TrackPage(listOf(Track("Library song", "Artist", "4:05", id = "spotify-id")), 1, null)
                }
            }
        )
        compose.setContent { SignedInReview(live) }
        compose.onNodeWithText(label(Res.string.no_tracks)).assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.refresh)).performClick()
        compose.onNodeWithText(LIBRARY_ERROR).assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.refresh)).performClick()
        compose.onNodeWithText("Library song").assertIsDisplayed()
        compose.onNodeWithText("0 / 1").assertIsDisplayed()
        card().performTouchInput { swipe(center, percentOffset(.85f, .5f)) }
        compose.onNodeWithText(label(Res.string.complete)).assertIsDisplayed()
    }

    @Test fun holdingTheCardStillCommitsOnlyTheFinalSwipe() {
        openApp()
        holdCard()
        compose.runOnIdle {
            assertEquals(null, store.state.value.gestures.draft)
            assertTrue(store.state.value.deck.history.isEmpty())
        }
        card().performTouchInput { down(percentOffset(.5f, .75f)) }
        compose.mainClock.advanceTimeBy(800)
        card().performTouchInput {
            moveTo(percentOffset(.5f, .35f), 100)
            moveTo(percentOffset(.5f, .75f), 100)
            moveTo(percentOffset(.85f, .75f), 100)
            up()
        }
        compose.onNodeWithText("Feeling Good").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(null, store.state.value.gestures.draft)
            val gestures = store.state.value.deck.history.single().gestures
            assertEquals(mapOf(LocalPlaylist(ReviewFixtures.DRIVING) to Direction.East), gestures)
        }
        openMenu(label(Res.string.playlists))
        compose.onNodeWithText(label(Res.string.added_count, "→", "1")).assertIsDisplayed()
        openMenu(label(Res.string.review))
        card().performTouchInput { swipe(center, percentOffset(.15f, .15f)) }
        compose.onNodeWithText(label(Res.string.complete)).assertIsDisplayed()
        compose.onNodeWithText(label(Res.string.undo_last)).performClick()
        compose.onNodeWithText(label(Res.string.undo)).performClick()
        compose.onNodeWithText("Mood Indigo").assertIsDisplayed()
        compose.runOnIdle { assertTrue(store.state.value.deck.history.isEmpty()) }
    }

    @Test fun newPlaylistCanReplaceSkipAndSurvivesReload() {
        openApp()
        openMenu(label(Res.string.playlists))
        compose.onNodeWithContentDescription(label(Res.string.new_playlist)).performClick()
        compose.onNodeWithText(label(Res.string.name)).performTextInput("Soul")
        compose.onNode(hasText(label(Res.string.create)) and hasAnyAncestor(isDialog())).performClick()
        openMenu(label(Res.string.gestures))
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(label(Res.string.north)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(label(Res.string.north)).performClick()
        compose.onNode(hasText(label(Res.string.north)) and hasAnyAncestor(isDialog())).assertIsDisplayed()
        val choiceBounds = compose.onNode(isDialog()).getUnclippedBoundsInRoot()
        compose.onNodeWithText(label(Res.string.playlist)).performClick()
        compose.onNodeWithText(label(Res.string.pick_playlist)).assertIsDisplayed()
        assertEquals(choiceBounds, compose.onNode(isDialog()).getUnclippedBoundsInRoot())
        compose.onNodeWithText(label(Res.string.search_playlists)).performTextInput("oUl")
        compose.onNodeWithText(label(Res.string.search_playlists)).performImeAction()
        val row = compose.onNode(hasText("Soul") and hasAnyAncestor(isDialog()))
        compose.waitUntil(5_000) { row.fetchSemanticsNode().boundsInRoot.width > 0 }
        val bounds = row.fetchSemanticsNode().boundsInRoot
        val dialog = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot
        assertEquals(dialog.left, bounds.left, 1f)
        assertEquals(dialog.right, bounds.right, 1f)
        row.performTouchInput { click(Offset(2.dp.toPx(), center.y)) }
        compose.runOnIdle {
            assertEquals(
                LocalPlaylist("Soul"),
                preferences.load().bindings.getValue(Direction.North).action
            )
        }
        openMenu(label(Res.string.playlists))
        compose.onNodeWithText("Soul").performClick()
        compose.onNodeWithText(label(Res.string.name)).performTextReplacement("Late Soul")
        compose.onNodeWithText(label(Res.string.save)).performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        compose.runOnIdle {
            val restored = preferences.load()
            val bound = restored.bindings.getValue(Direction.North).action
            assertEquals(LocalPlaylist("Soul"), bound)
            assertEquals("Late Soul", restored.catalog.playlistName(bound))
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Late Soul"))
        compose.onNodeWithText("Late Soul").assertIsDisplayed()
        openMenu(label(Res.string.review))
        holdCard()
        compose.onNodeWithText(label(Res.string.apply)).assertDoesNotExist()
        card().performTouchInput { swipe(center, percentOffset(.5f, .1f)) }
        compose.onNodeWithText("Feeling Good").assertIsDisplayed()
    }

    @Test fun settingsRequiresConfirmationToReturnReviewedTracks() {
        openApp()
        card().performTouchInput { swipe(center, percentOffset(.5f, .12f)) }
        openMenu(label(Res.string.settings))
        val row = compose.onNode(hasText(label(Res.string.reset_history)) and hasClickAction())
        row.performTouchInput { click(Offset(width - 2.dp.toPx(), center.y)) }
        compose.onNodeWithText(label(Res.string.cancel)).performClick()
        compose.runOnIdle { assertEquals(1, store.state.value.deck.history.size) }
        compose.onNodeWithText(label(Res.string.reset_history)).performClick()
        compose.onNodeWithText(label(Res.string.confirm_reset)).performClick()
        openMenu(label(Res.string.review))
        compose.onNodeWithText("0 / 2").assertIsDisplayed()
        compose.onNodeWithText("Mood Indigo").assertIsDisplayed()
    }

    @Test fun cardButtonsOpenAndPlayWithoutMovingTheDeck() {
        val track = Track("Title", "Artist", "4:00", id = "id1", durationMs = 240_000)
        val live = DefaultReviewStore(preferences, initialTracks = listOf(track))
        var opened: String? = null
        val handler = object : UriHandler {
            override fun openUri(uri: String) { opened = uri }
        }
        val commands = mutableListOf<Boolean>()
        var playingId: String? = track.id
        val release = CompletableDeferred<Unit>()
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                ReviewHome(
                    live,
                    object : TrackPlayer {
                        override suspend fun status() = PlaybackStatus(playingId)
                        override suspend fun setPlaying(track: Track, playing: Boolean): PlaybackConfirmed {
                            commands.add(playing)
                            release.await()
                            playingId = track.id.takeIf { playing }
                            return PlaybackConfirmed
                        }
                    }
                )
            }
        }
        val open = compose.onNodeWithContentDescription(label(Res.string.open_track))
        val play = compose.onNodeWithContentDescription(label(Res.string.play_connect))
        compose.waitForIdle()
        val cover = compose.onNodeWithTag("album-cover-${track.id}").fetchSemanticsNode().boundsInRoot
        val left = open.fetchSemanticsNode().boundsInRoot
        val pause = compose.onNodeWithContentDescription(label(Res.string.pause_connect))
        val middle = pause.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Card $cover, Spotify $left",
            left.center.x < cover.center.x && left.center.y < cover.center.y
        )
        assertEquals(cover.center.x, middle.center.x, 2f)
        assertEquals(cover.center.y, middle.center.y, 2f)
        open.performTouchInput { click() }
        pause.performTouchInput { click() }
        pause.assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals("https://open.spotify.com/track/id1", opened)
            assertEquals(listOf(false), commands)
            assertTrue(live.state.value.deck.history.isEmpty())
            assertEquals(null, live.state.value.gestures.draft)
        }
        release.complete(Unit)
        play.performTouchInput { click() }
        pause.assertIsDisplayed()
        val cardBounds = card().fetchSemanticsNode().boundsInRoot
        card().performTouchInput {
            down(middle.center - cardBounds.topLeft)
            moveBy(Offset(42.dp.toPx(), 0f))
        }
        assertTrue(open.fetchSemanticsNode().boundsInRoot.center.x > left.center.x + 2f)
        assertTrue(pause.fetchSemanticsNode().boundsInRoot.center.x > middle.center.x + 2f)
        card().performTouchInput { up() }
        compose.runOnIdle {
            assertTrue(live.state.value.deck.history.isEmpty())
            assertEquals(listOf(false, true), commands)
        }
    }

    @Test fun drawerOpensRepositoryAndSignsOut() {
        var opened: String? = null
        var signedOut = false
        val handler = object : UriHandler {
            override fun openUri(uri: String) { opened = uri }
        }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                ReviewHome(store) {
                    signedOut = true
                    true
                }
            }
        }
        openMenu("GitHub")
        compose.runOnIdle { assertEquals("https://github.com/moonless-linew/spotify-organiser", opened) }
        openMenu(label(Res.string.sign_out))
        compose.waitUntil(5_000) { signedOut }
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
        runBlocking {
            for ((direction, binding) in state.bindings) {
                if (binding.enabled) store.dispatch(ToggleGesture(direction))
            }
        }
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
