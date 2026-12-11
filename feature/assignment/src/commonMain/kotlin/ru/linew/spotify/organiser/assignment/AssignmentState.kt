package ru.linew.spotify.organiser.assignment

import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettings
import ru.linew.spotify.organiser.strings.UiText

data class AssignmentState(val settings: ReviewSettings, val loading: Boolean, val error: UiText?)
