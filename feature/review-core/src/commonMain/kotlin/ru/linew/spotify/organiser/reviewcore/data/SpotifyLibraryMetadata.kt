package ru.linew.spotify.organiser.reviewcore.data

import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistInfo
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistWriter

class SpotifyLibraryMetadata(private val api: SpotifyLibraryApi) : LibraryMetadataRepository, PlaylistWriter {
    override suspend fun accountId() = api.accountId()
    override suspend fun playlists() = api.ownedPlaylists().associate {
        it.id to PlaylistInfo(it.name, it.owner, it.coverUrl)
    }
    override suspend fun createPrivatePlaylist(name: String) = api.createPrivatePlaylist(name).let {
        it.id to PlaylistInfo(it.name, it.owner, it.coverUrl)
    }
    override suspend fun uploadCover(id: String, jpeg: ByteArray) = api.uploadPlaylistCover(id, jpeg)
}
