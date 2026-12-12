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
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage
import ru.linew.spotify.organiser.reviewcore.domain.ReviewWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewedCard
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.reviewcore.domain.TrackPage
import ru.linew.spotify.organiser.reviewcore.domain.playlistName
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
    private val storage: ReviewStorage? = null,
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

    private var importing: LibraryImport? = null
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
                current.value = latest.copy(
                    settings = latest.settings.withOwnedPlaylists(playlists, preferences),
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
            val settings = current.value.settings
            require(settings.playlistActions.none { settings.playlistName(it).equals(title, true) })
            dispatch(CreateLocalPlaylist(title))
            return LocalPlaylist(current.value.settings.playlists.last())
        }
        val generation = sessionGeneration
        return playlistLock.withLock {
            check(generation == sessionGeneration)
            val (id, info) = requireNotNull(writer).createPrivatePlaylist(title)
            check(generation == sessionGeneration)
            val latest = current.value
            val catalog = latest.settings.spotifyPlaylists + (id to info)
            current.value = latest.copy(settings = latest.settings.withOwnedPlaylists(catalog, preferences))
            SpotifyPlaylist(id)
        }
    }

    suspend fun editPlaylist(action: Action, name: String, jpeg: ByteArray?) {
        val title = name.trim()
        require(title.isNotEmpty() && title.length <= MAX_PLAYLIST_NAME_LENGTH)
        val generation = sessionGeneration
        playlistLock.withLock {
            val settings = current.value.settings
            check(generation == sessionGeneration && action in settings.playlistActions)
            if (settings.playlistName(action) != title) {
                if (action is SpotifyPlaylist) requireNotNull(writer).renamePlaylist(action.id, title)
                check(generation == sessionGeneration)
                val latest = current.value
                val renamed = latest.settings.renamePlaylist(action, title)
                if (action is LocalPlaylist) preferences.save(renamed)
                current.value = latest.copy(settings = renamed)
            }
            if (jpeg != null) {
                if (action is SpotifyPlaylist) requireNotNull(writer).uploadCover(action.id, jpeg)
                check(generation == sessionGeneration)
                val latest = current.value
                val covers = latest.settings.coverPreviews + (action to jpeg)
                current.value = latest.copy(settings = latest.settings.copy(coverPreviews = covers))
            }
        }
    }

    fun clearSession() {
        sessionGeneration++
        importing = null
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
                prepareImport(generation)
                if (generation != sessionGeneration) return@withLock
                val page = source.load(offset)
                if (generation != sessionGeneration) return@withLock
                val batch = requireNotNull(importing)
                val next = batch.accept(page)
                if (next == null) {
                    batch.persistChanges(account, storage?.library, decisions.values)
                    if (generation != sessionGeneration) return@withLock
                    importing = null
                }
                current.value = batch.update(current.value, page, next, decisions)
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

    private suspend fun prepareImport(generation: Long) {
        if (importing != null) return
        val id = if (storage != null) requireNotNull(metadata).accountId() else null
        val saved = id?.let { storage?.library?.load(it) }
        if (generation != sessionGeneration) return
        account = id
        if (id != null) decisions = LinkedHashMap(storage?.history?.load(id).orEmpty())
        importing = LibraryImport(saved)
        if (saved != null) {
            current.value = current.value.copy(tracks = emptyList())
                .mergePage(TrackPage(saved, saved.size, null), decisions).copy(refreshOffset = 0)
        }
    }

    suspend fun perform(intent: ReviewIntent) {
        val remote = writer
        val initial = current.value
        if (intent == RetryReviewWrite && remote != null) {
            syncPending(remote)
        } else if (initial.canPerform(intent)) {
            val change = remote?.let { initial.writeFor(intent, decisions) }
            if (change != null) {
                enqueue(change)
                if (!current.value.writeFailed && change.needsSync) syncPending(remote)
            } else {
                dispatch(intent)
            }
        }
    }

    private fun enqueue(change: ReviewedCard) {
        val id = requireNotNull(change.track).id
        val state = current.value
        val history = if (change.undoing) state.history.dropLast(1) else state.history + change
        current.value = state.copy(history = history, selectedGestures = null, undoing = change.undoing)
        decisions[id] = change
        try {
            account?.let { storage?.history?.save(it, decisions) }
        } catch (_: Exception) {
            current.value = current.value.copy(writeFailed = true)
        }
    }

    private suspend fun syncPending(remote: ReviewWriter) {
        if (current.value.writing) return
        val generation = sessionGeneration
        fun checkpoint() = check(generation == sessionGeneration)
        current.value = current.value.copy(writing = true, writeFailed = false)
        try {
            remote.drainQueue(decisions, ::checkpoint) { account?.let { storage?.history?.save(it, decisions) } }
            current.value = current.value.copy(undoing = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (generation == sessionGeneration) current.value = current.value.copy(writeFailed = true)
        } finally {
            if (generation == sessionGeneration) {
                val pending = decisions.values.any { it.needsSync }
                current.value = current.value.copy(writing = false, writeFailed = current.value.writeFailed || pending)
            }
        }
    }

    fun dispatch(intent: ReviewIntent) {
        val previous = current.value
        val next = previous.reduce(intent, shuffleOnRestart = library != null)
        if (previous.history.size != next.history.size || intent == RestartReview) {
            val updated = next.updatedDecisions(previous, intent, decisions)
            account?.let { storage?.history?.save(it, updated) }
            decisions = updated
        }
        if (next.settings != previous.settings) preferences.save(next.settings)
        current.value = next
    }
}
