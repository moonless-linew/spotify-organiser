package ru.linew.spotify.organiser.reviewcore.data

import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistInfo
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistWriter

class SpotifyLibraryMetadata(private val api: SpotifyLibraryApi) : LibraryMetadataRepository, PlaylistWriter {
    override suspend fun setLiked(trackId: String, liked: Boolean) = api.review.setLiked(trackId, liked)
    override suspend fun playlistOccurrences(id: String, trackId: String) = api.review.playlistOccurrences(id, trackId)
    override suspend fun setPlaylistTrack(
        id: String,
        trackId: String,
        add: Boolean
    ) = api.review.setPlaylistTrack(id, trackId, add)

    override suspend fun accountId() = api.accountId()
    override suspend fun playlists() = api.ownedPlaylists().associate {
        it.id to PlaylistInfo(it.name, it.owner, it.coverUrl)
    }
    override suspend fun createPrivatePlaylist(name: String) = api.createPrivatePlaylist(name).let {
        it.id to PlaylistInfo(it.name, it.owner, it.coverUrl)
    }
    override suspend fun renamePlaylist(id: String, name: String) = api.renamePlaylist(id, name)
    override suspend fun uploadCover(id: String, jpeg: ByteArray) = api.uploadPlaylistCover(id, jpeg)
}
