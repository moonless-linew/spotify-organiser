package ru.linew.spotify.organiser.gestures

import androidx.compose.runtime.Composable
import ru.linew.spotify.organiser.assignment.AssignmentEntry
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore

interface GesturesEntry {
    @Composable
    fun Content(store: ReviewStore, assignment: AssignmentEntry)
}
