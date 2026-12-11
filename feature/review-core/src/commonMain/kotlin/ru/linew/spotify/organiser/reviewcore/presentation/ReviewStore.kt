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
import ru.linew.spotify.organiser.reviewcore.domain.ReviewHistoryRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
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
    private val pendingTracks = linkedMapOf<String, Track>()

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
        pendingTracks.clear()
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
                val latest = current.value
                page.tracks.forEach { pendingTracks[it.id] = it }
                if (page.nextOffset != null) {
                    current.value = latest.copy(nextOffset = page.nextOffset, total = page.total)
                } else {
                    val reviewed = decisions.keys.mapNotNull(pendingTracks::get)
                    val remaining = pendingTracks.values.filterNot { it.id in decisions }.shuffled()
                    current.value =
                        latest.copy(
                            tracks = reviewed + remaining,
                            total = reviewed.size + remaining.size,
                            history = reviewed.map { decisions.getValue(it.id) },
                            nextOffset = null,
                        )
                    pendingTracks.clear()
                }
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
            accountId != null &&
            (previous.history.size != next.history.size || intent == RestartReview)
        ) {
            val updated = LinkedHashMap(decisions)
            when {
                intent == RestartReview -> updated.clear()
                next.history.size < previous.history.size ->
                    updated.remove(requireNotNull(next.track).id)
                else -> updated[requireNotNull(previous.track).id] = next.history.last()
            }
            progress?.save(accountId, updated)
            decisions = updated
        }
    }
}
