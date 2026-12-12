package ru.linew.spotify.organiser.review.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SwipeVector
import ru.linew.spotify.organiser.reviewcore.domain.SyncOperation
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.presentation.CardDeck
import ru.linew.spotify.organiser.reviewcore.presentation.LibraryLoad
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewState
import ru.linew.spotify.organiser.reviewcore.presentation.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewUiMapperTest {
    private val tracks = List(TRACK_COUNT) { Track(TITLE, ARTIST, DURATION, id = it.toString()) }
    private val decision = ReviewedCard(mapOf(SkipTrack to Direction.North), SwipeVector.up)

    @Test
    fun deckContainsOnlyVisibleCardsAndRecentDecisionsInReverseOrder() {
        val review = ReviewState(deck = CardDeck(tracks, listOf(decision, decision)))
        val deck = ReviewUiMapper.deck(review)

        assertEquals(tracks.subList(2, 5), deck.cards)
        assertEquals(tracks.take(2).reversed(), deck.history.recent.map { it.track }.toList())
        assertEquals(setOf(Direction.North, Direction.South), deck.gestures.active.keys)
        assertTrue(deck.canUndo)
    }

    @Test
    fun importProgressDoesNotRevealCardsAndFailedWritesDisableSwipes() {
        val review = ReviewState(deck = CardDeck(tracks), library = LibraryLoad(tracks.size))
        val importing = ReviewUiMapper.deck(review)
        assertTrue(importing.cards.isEmpty())
        assertEquals(tracks.size, importing.library.imported)

        val failed = ReviewUiMapper.deck(
            review.copy(library = LibraryLoad(), sync = SyncState.Failed(SyncOperation.Save))
        )
        assertTrue(failed.writeFailed)
        assertFalse(failed.acceptsSwipes)
        assertFalse(failed.canUndo)
    }

    private companion object {
        const val TRACK_COUNT = 6
        const val TITLE = "Song"
        const val ARTIST = "Artist"
        const val DURATION = "3:00"
    }
}
