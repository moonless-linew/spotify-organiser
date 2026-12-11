package ru.linew.spotify.organiser.reviewcore.presentation

import ru.linew.spotify.organiser.reviewcore.domain.Binding
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistInfo
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.SkipTrack
import ru.linew.spotify.organiser.reviewcore.domain.SpotifyPlaylist

internal fun ReviewSettings.withOwnedPlaylists(
    catalog: Map<String, PlaylistInfo>,
    preferences: ReviewSettingsRepository,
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
            updated[side] = Binding(id?.let(::SpotifyPlaylist) ?: SkipTrack, enabled = id != null, autoPlaylist = true)
        }
    }
    val covers = coverPreviews.filterKeys { action ->
        action is SpotifyPlaylist && action.id in catalog &&
            catalog[action.id]?.coverUrl == spotifyPlaylists[action.id]?.coverUrl
    }
    val next = copy(spotifyPlaylists = catalog, bindings = updated, coverPreviews = covers)
    if (updated != bindings) preferences.save(next)
    return next
}
