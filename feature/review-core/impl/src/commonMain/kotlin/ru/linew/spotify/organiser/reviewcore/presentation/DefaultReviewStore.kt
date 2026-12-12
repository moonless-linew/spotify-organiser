package ru.linew.spotify.organiser.reviewcore.presentation

import kotlinx.coroutines.flow.asStateFlow
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage
import ru.linew.spotify.organiser.reviewcore.domain.Track

class DefaultReviewStore(
    private val preferences: ReviewSettingsRepository,
    private val library: LikedTracksRepository? = null,
    initialTracks: List<Track> = emptyList(),
    private val metadata: LibraryMetadataRepository? = null,
    writer: PlaylistWriter? = null,
    storage: ReviewStorage? = null,
) : ReviewSessionStore {
    private val session = ReviewSession(initialState(initialTracks), storage?.history)
    private val importer = LibraryImporter(session, library, metadata, storage)
    private val playlists = PlaylistManager(session, preferences, metadata, writer)
    private val queue = writer?.let { ReviewSyncQueue(session, it) }

    override val state = session.current.asStateFlow()

    override suspend fun dispatch(intent: ReviewIntent) {
        val previous = state.value
        if (!ReviewReducer.accepts(previous, intent)) return

        if (intent == RetryReviewWrite) {
            queue?.retry()
            return
        }

        val next = ReviewReducer.reduce(previous, intent, shuffleOnRestart = library != null)
        val change = queue?.writeFor(previous, intent, next)
        if (change != null) {
            queue.enqueue(next, change)
        } else {
            session.history.applyLocal(previous, next, intent)
            if (next.settings != previous.settings) preferences.save(next.settings)
            session.current.value = next
        }
    }

    override suspend fun updateGesture(intent: GestureIntent) = dispatch(intent)

    override suspend fun loadPage(offset: Int) = importer.loadPage(offset)

    override suspend fun loadPlaylists(refresh: Boolean) = playlists.loadPlaylists(refresh)

    override suspend fun createPlaylist(name: String): Action = playlists.createPlaylist(name)

    override suspend fun editPlaylist(action: Action, name: String, jpeg: ByteArray?) =
        playlists.editPlaylist(action, name, jpeg)

    override fun clearSession() {
        importer.reset()
        session.reset(initialState(emptyList()))
    }

    private fun initialState(tracks: List<Track>): ReviewState {
        val saved = preferences.load()
        val catalog = saved.catalog.copy(useSpotifyCatalog = metadata != null)
        val status = if (metadata == null) PlaylistLoad.Idle else PlaylistLoad.Loading

        return ReviewState(
            deck = CardDeck(tracks),
            library = LibraryLoad(nextOffset = if (library != null) 0 else null),
            playlists = ReviewPlaylists(catalog, status),
            gestures = ReviewGestures(saved.bindings),
        )
    }
}
