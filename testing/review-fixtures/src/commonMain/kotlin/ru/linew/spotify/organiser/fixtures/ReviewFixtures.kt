package ru.linew.spotify.organiser.fixtures

import ru.linew.spotify.organiser.reviewcore.domain.Binding
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.LocalPlaylist
import ru.linew.spotify.organiser.reviewcore.domain.PlaylistCatalog
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.Track

object ReviewFixtures {
    const val DRIVING = "On the Road"
    const val MORNING = "Morning"
    private const val JAZZ = "Late Night Jazz"
    private const val REPEAT = "On Repeat"
    private const val EVENING = "Quiet Evening"
    private const val FOCUS = "Focus"

    private const val INDIGO_TITLE = "Mood Indigo"
    private const val INDIGO_ARTIST = "Frank Sinatra"
    private const val INDIGO_DURATION = "3:30"
    private const val INDIGO_ID = "demo-indigo"
    private const val INDIGO_GENRE = "Jazz"
    private const val INDIGO_COVER = "mood_indigo.png"
    private const val FEELING_TITLE = "Feeling Good"
    private const val FEELING_ARTIST = "Nina Simone"
    private const val FEELING_DURATION = "2:54"
    private const val FEELING_ID = "demo-good"
    private const val FEELING_GENRE = "Soul"
    private const val FEELING_COVER = "feeling_good.png"

    val exampleTracks =
        listOf(
            Track(
                INDIGO_TITLE,
                INDIGO_ARTIST,
                INDIGO_DURATION,
                id = INDIGO_ID,
                genre = INDIGO_GENRE,
                sampleCover = INDIGO_COVER,
            ),
            Track(
                FEELING_TITLE,
                FEELING_ARTIST,
                FEELING_DURATION,
                id = FEELING_ID,
                genre = FEELING_GENRE,
                sampleCover = FEELING_COVER,
            ),
        )

    val settings: ReviewSettings = ReviewSettings.initial().let { defaults ->
        defaults.copy(
            catalog = PlaylistCatalog(listOf(JAZZ, DRIVING, REPEAT, EVENING, FOCUS, MORNING)),
            bindings = defaults.bindings + mapOf(
                Direction.NorthEast to Binding(LocalPlaylist(REPEAT), enabled = false),
                Direction.East to Binding(LocalPlaylist(DRIVING)),
                Direction.SouthEast to Binding(LocalPlaylist(EVENING), enabled = false),
                Direction.SouthWest to Binding(LocalPlaylist(FOCUS), enabled = false),
                Direction.West to Binding(LocalPlaylist(JAZZ)),
                Direction.NorthWest to Binding(LocalPlaylist(MORNING), enabled = false),
            ),
        )
    }

    fun preferences(): ReviewSettingsRepository = object : ReviewSettingsRepository {
        private var current = settings

        override fun load() = current

        override fun save(settings: ReviewSettings) {
            current = settings
        }
    }
}
