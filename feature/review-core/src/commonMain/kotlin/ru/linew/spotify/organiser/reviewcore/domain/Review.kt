package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.LiteralText
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.UiText
import ru.linew.spotify.organiser.strings.playlist_unavailable
import ru.linew.spotify.organiser.strings.skip
import ru.linew.spotify.organiser.strings.unlike

fun ReviewSettings.playlistName(action: Action?): String? = when (action) {
    is LocalPlaylist -> localPlaylistNames[action.name] ?: action.name
    is SpotifyPlaylist -> spotifyPlaylists[action.id]?.name
    else -> null
}

fun ReviewSettings.label(action: Action): UiText =
    when (action) {
        SkipTrack -> ResourceText(Res.string.skip)
        RemoveLike -> ResourceText(Res.string.unlike)
        is LocalPlaylist, is SpotifyPlaylist ->
            playlistName(action)?.let(::LiteralText)
                ?: ResourceText(Res.string.playlist_unavailable)
    }

val exampleTracks =
    listOf(
        Track(
            "Mood Indigo",
            "Frank Sinatra",
            "3:30",
            id = "demo-indigo",
            genre = "Джаз",
            sampleCover = "mood_indigo.png",
        ),
        Track(
            "Feeling Good",
            "Nina Simone",
            "2:54",
            id = "demo-good",
            genre = "Соул",
            sampleCover = "feeling_good.png",
        ),
    )
