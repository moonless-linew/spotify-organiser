package ru.linew.spotify.organiser.playlists.presentation

import org.jetbrains.compose.resources.StringResource
import ru.linew.spotify.organiser.reviewcore.domain.Action

data class PlaylistEditor(
    val target: Action? = null,
    val name: String = EMPTY_NAME,
    val cover: ByteArray? = null,
    val saving: Boolean = false,
    val error: StringResource? = null,
) {
    private companion object {
        const val EMPTY_NAME = ""
    }
}
