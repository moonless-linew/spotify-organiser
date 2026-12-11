package ru.linew.spotify.organiser.reviewcore.presentation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.LibraryLoadException
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistWriter
import ru.linew.spotify.organiser.reviewcore.domain.RemoveLike
import ru.linew.spotify.organiser.reviewcore.domain.ReviewHistoryRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.playlist_error
import ru.linew.spotify.organiser.strings.tracks_error

const val MAX_PLAYLIST_NAME_LENGTH = 60

class ReviewStore(
    private val preferences: ReviewSettingsRepository,
    private val library: LikedTracksRepository? = null,
    initialTracks: List<Track> = emptyList(),
    private val metadata: LibraryMetadataRepository? = null,
    private val writer: PlaylistWriter? = null,
    private val progress: ReviewHistoryRepository? = null,
) {
    private val current =
        MutableStateFlow(
            ReviewState(
                preferences.load().copy(useSpotifyCatalog = metadata != null),
                tracks = initialTracks,
                hasSpotifyCatalog = metadata != null,
                playlistsLoading = metadata != null,
                nextOffset = if (library != null) 0 else null,
            )
        )
    val state = current.asStateFlow()

    private val playlistLock = Mutex()
    private val pageLock = Mutex()
    private var sessionGeneration = 0L

    private var account: String? = null
    private var decisions = linkedMapOf<String, ReviewedCard>()

    suspend fun loadPlaylists(refresh: Boolean = false) {
        val source = metadata ?: return
        val generation = sessionGeneration
        playlistLock.withLock {
            if (generation != sessionGeneration || (!refresh && !current.value.playlistsLoading)) {
                return@withLock
            }
            current.value = current.value.copy(playlistsLoading = true, playlistsError = null)
            try {
                val playlists = source.playlists()
                if (generation != sessionGeneration) return@withLock
                val latest = current.value
                current.value =
                    latest.copy(
                        settings =
                        latest.settings.copy(
                            spotifyPlaylists = playlists,
                            coverPreviews =
                            latest.settings.coverPreviews.filterKeys { action ->
                                action is SpotifyPlaylist &&
                                    action.id in playlists &&
                                    playlists[action.id]?.coverUrl ==
                                    latest.settings.spotifyPlaylists[action.id]
                                        ?.coverUrl
                            },
                        ),
                        playlistsLoading = false,
                        playlistsError = null,
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (generation == sessionGeneration) {
                    current.value =
                        current.value.copy(
                            playlistsLoading = false,
                            playlistsError = ResourceText(Res.string.playlist_error),
                        )
                }
            }
        }
    }

    suspend fun createPlaylist(name: String): Action {
        val title = name.trim()
        require(title.isNotEmpty() && title.length <= MAX_PLAYLIST_NAME_LENGTH)
        if (metadata == null) {
            require(current.value.settings.playlists.none { it.equals(title, true) })
            dispatch(CreateLocalPlaylist(title))
            return LocalPlaylist(title)
        }
        val generation = sessionGeneration
        return playlistLock.withLock {
            check(generation == sessionGeneration)
            val (id, info) = requireNotNull(writer).createPrivatePlaylist(title)
            check(generation == sessionGeneration)
            val latest = current.value
            val playlists = latest.settings.spotifyPlaylists + (id to info)
            current.value =
                latest.copy(settings = latest.settings.copy(spotifyPlaylists = playlists))
            SpotifyPlaylist(id)
        }
    }

    suspend fun setPlaylistCover(action: Action, jpeg: ByteArray) {
        val generation = sessionGeneration
        playlistLock.withLock {
            check(
                generation == sessionGeneration && action in current.value.settings.playlistActions
            )
            if (action is SpotifyPlaylist) requireNotNull(writer).uploadCover(action.id, jpeg)
            check(generation == sessionGeneration)
            val latest = current.value
            val covers = latest.settings.coverPreviews + (action to jpeg)
            current.value = latest.copy(settings = latest.settings.copy(coverPreviews = covers))
        }
    }

    fun clearSession() {
        sessionGeneration++
        account = null
        decisions.clear()
        current.value =
            ReviewState(
                settings = preferences.load().copy(useSpotifyCatalog = metadata != null),
                nextOffset = if (library != null) 0 else null,
                hasSpotifyCatalog = metadata != null,
                playlistsLoading = metadata != null,
            )
    }

    // Repository and platform storage errors both leave the page available for retry.
    @Suppress("TooGenericExceptionCaught")
    suspend fun loadPage(offset: Int) {
        val source = library ?: return
        val generation = sessionGeneration
        pageLock.withLock {
            if (generation != sessionGeneration || current.value.requestedOffset != offset) {
                return@withLock
            }
            try {
                if (progress != null && account == null) {
                    val id = requireNotNull(metadata).accountId()
                    if (generation != sessionGeneration) return@withLock
                    decisions = LinkedHashMap(progress.load(id))
                    account = id
                }
                val page = source.load(offset)
                if (generation != sessionGeneration) return@withLock
                current.value = current.value.mergePage(page, decisions)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@withLock
                val message =
                    (e as? LibraryLoadException)?.userMessage
                        ?: ResourceText(Res.string.tracks_error)
                current.value = current.value.copy(loadError = message)
            }
        }
    }

    /** Runs a review gesture against Spotify; settings and demo gestures stay synchronous. */
    suspend fun perform(intent: ReviewIntent) {
        val remote = writer
        val initial = current.value
        if (initial.writing || (initial.writeFailed && intent != RetryReviewWrite)) return
        val change = if (remote == null) null else initial.writeFor(intent, decisions)
        if (change != null && remote != null) {
            writeReview(remote, change)
        } else {
            dispatch(intent)
            if (intent == RestartReview && remote != null) {
                current.value = current.value.copy(tracks = emptyList(), total = 0, nextOffset = 0, loadError = null)
            }
        }
    }

    private suspend fun writeReview(remote: ReviewWriter, change: ReviewedCard) {
        val generation = sessionGeneration
        current.value = current.value.copy(writing = true)
        try {
            pageLock.withLock {
                val track = requireNotNull(change.track)
                fun checkpoint() = check(sessionGeneration == generation)
                checkpoint()
                record(track.id, change)
                val completed = remote.sync(change, ::checkpoint) { updated ->
                    checkpoint()
                    record(track.id, updated)
                }
                checkpoint()
                val latest = current.value
                val history = if (change.undoing) latest.history.dropLast(1) else latest.history + completed
                val updated = LinkedHashMap(decisions)
                if (change.undoing) updated.remove(track.id) else updated[track.id] = completed
                account?.let { progress?.save(it, updated) }
                decisions = updated
                // Removing a fetched item shifts every later Spotify offset one place left.
                val rewind = !change.undoing && RemoveLike in change.gestures
                current.value = latest.copy(
                    history = history, selectedGestures = null, writeFailed = false,
                    nextOffset = latest.nextOffset?.let { if (rewind) (it - 1).coerceAtLeast(0) else it }
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (generation == sessionGeneration) current.value = current.value.copy(writeFailed = true)
        } finally {
            if (generation == sessionGeneration) {
                current.value = current.value.copy(
                    writing = false,
                    writeFailed = current.value.writeFailed || decisions.values.any { it.pending || it.undoing }
                )
            }
        }
    }

    private fun record(id: String, card: ReviewedCard?) {
        val updated = LinkedHashMap(decisions)
        if (card == null) updated.remove(id) else updated[id] = card
        decisions = updated
        account?.let { progress?.save(it, updated) }
    }

    fun dispatch(intent: ReviewIntent) {
        val previous = current.value
        val next = previous.reduce(intent, shuffleOnRestart = library != null)
        persistHistory(previous, next, intent)
        if (next.settings != previous.settings) preferences.save(next.settings)
        current.value = next
    }

    private fun persistHistory(previous: ReviewState, next: ReviewState, intent: ReviewIntent) {
        val accountId = account
        if (
            previous.history.size != next.history.size || intent == RestartReview
        ) {
            val updated = LinkedHashMap(decisions)
            when {
                intent == RestartReview -> updated.clear()
                next.history.size < previous.history.size ->
                    updated.remove(requireNotNull(next.track).id)
                else -> updated[requireNotNull(previous.track).id] = next.history.last()
            }
            accountId?.let { progress?.save(it, updated) }
            decisions = updated
        }
    }
}
