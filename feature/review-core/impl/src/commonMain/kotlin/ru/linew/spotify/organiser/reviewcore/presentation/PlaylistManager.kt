package ru.linew.spotify.organiser.reviewcore.presentation

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.reviewcore.domain.Action
import ru.linew.spotify.organiser.reviewcore.domain.Binding
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistInfo
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistWriter
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.playlist_error

internal class PlaylistManager(
    private val session: ReviewSession,
    private val preferences: ReviewSettingsRepository,
    private val metadata: LibraryMetadataRepository?,
    private val writer: PlaylistWriter?,
) {
    private val current = session.current
    private val playlistLock = Mutex()

    suspend fun loadPlaylists(refresh: Boolean = false) {
        val source = metadata ?: return
        val generation = session.generation

        playlistLock.withLock {
            if (generation != session.generation || (!refresh && !current.value.playlists.loading)) {
                return@withLock
            }

            current.value = current.value.withStatus(PlaylistLoad.Loading)

            runCatchingCancellable {
                val playlists = source.playlists()
                if (generation != session.generation) return@withLock

                val latest = current.value
                val updated = latest.settings.withOwnedPlaylists(playlists)
                current.value = latest.withSettings(updated).withStatus(PlaylistLoad.Idle)
            }.onFailure {
                if (generation == session.generation) {
                    val failure = PlaylistLoad.Failed(ResourceText(Res.string.playlist_error))
                    current.value = current.value.withStatus(failure)
                }
            }
        }
    }

    private fun ReviewState.withStatus(status: PlaylistLoad) = copy(playlists = playlists.copy(status = status))

    suspend fun createPlaylist(name: String): Action {
        val title = name.trim()
        require(title.isNotEmpty() && title.length <= MAX_PLAYLIST_NAME_LENGTH)

        if (metadata == null) {
            val settings = current.value.settings
            require(settings.catalog.playlistActions.none { settings.catalog.playlistName(it).equals(title, true) })

            val next = ReviewReducer.reduce(current.value, CreateLocalPlaylist(title), shuffleOnRestart = false)
            preferences.save(next.settings)
            current.value = next
            return LocalPlaylist(current.value.settings.catalog.playlists.last())
        }

        val generation = session.generation
        return playlistLock.withLock {
            check(generation == session.generation)

            val (id, info) = requireNotNull(writer).createPrivatePlaylist(title)
            check(generation == session.generation)

            val latest = current.value
            val catalog = latest.settings.catalog.spotifyPlaylists + (id to info)
            current.value = latest.withSettings(latest.settings.withOwnedPlaylists(catalog))
            SpotifyPlaylist(id)
        }
    }

    suspend fun editPlaylist(action: Action, name: String, jpeg: ByteArray?) {
        val title = name.trim()
        require(title.isNotEmpty() && title.length <= MAX_PLAYLIST_NAME_LENGTH)

        val generation = session.generation

        playlistLock.withLock {
            val settings = current.value.settings
            check(generation == session.generation && action in settings.catalog.playlistActions)

            if (settings.catalog.playlistName(action) != title) {
                if (action is SpotifyPlaylist) requireNotNull(writer).renamePlaylist(action.id, title)
                check(generation == session.generation)

                val latest = current.value
                val renamed = latest.settings.renamePlaylist(action, title)
                if (action is LocalPlaylist) preferences.save(renamed)
                current.value = latest.withSettings(renamed)
            }

            if (jpeg != null) {
                if (action is SpotifyPlaylist) requireNotNull(writer).uploadCover(action.id, jpeg)
                check(generation == session.generation)

                val latest = current.value
                val catalog = latest.playlists.catalog
                val updated = catalog.copy(coverPreviews = catalog.coverPreviews + (action to jpeg))
                current.value = latest.copy(playlists = latest.playlists.copy(catalog = updated))
            }
        }
    }

    private fun ReviewSettings.renamePlaylist(action: Action, title: String): ReviewSettings = when (action) {
        is SpotifyPlaylist -> {
            val renamed = catalog.spotifyPlaylists.getValue(action.id).copy(name = title)
            copy(catalog = catalog.copy(spotifyPlaylists = catalog.spotifyPlaylists + (action.id to renamed)))
        }
        is LocalPlaylist -> {
            val duplicate = catalog.playlistActions.any {
                it != action && catalog.playlistName(it).equals(title, ignoreCase = true)
            }
            require(!duplicate)
            copy(catalog = catalog.copy(localPlaylistNames = catalog.localPlaylistNames + (action.name to title)))
        }
        else -> error(EXPECTED_PLAYLIST)
    }

    private fun ReviewSettings.withOwnedPlaylists(
        catalog: Map<String, PlaylistInfo>,
    ): ReviewSettings {
        val sides = listOf(Direction.West, Direction.East)
        val assigned = sides.mapNotNull { (bindings.getValue(it).action as? SpotifyPlaylist)?.id }
        val candidates = (catalog.keys - assigned.toSet()).toMutableList()
        val updated = bindings.toMutableMap()

        for (side in sides) {
            val binding = bindings.getValue(side)
            if (binding.autoPlaylist && (binding.action as? SpotifyPlaylist)?.id !in catalog) {
                val id = candidates.randomOrNull()
                if (id != null) candidates.remove(id)
                updated[side] = Binding(
                    id?.let(::SpotifyPlaylist) ?: SkipTrack,
                    enabled = id != null,
                    autoPlaylist = true,
                )
            }
        }

        val covers = this.catalog.coverPreviews.filterKeys { action ->
            action is SpotifyPlaylist && action.id in catalog &&
                catalog[action.id]?.coverUrl == this.catalog.spotifyPlaylists[action.id]?.coverUrl
        }
        val owned = this.catalog.copy(spotifyPlaylists = catalog, coverPreviews = covers)
        val next = copy(catalog = owned, bindings = updated)
        if (updated != bindings) preferences.save(next)
        return next
    }

    private companion object {
        const val EXPECTED_PLAYLIST = "Expected a playlist"
    }
}
