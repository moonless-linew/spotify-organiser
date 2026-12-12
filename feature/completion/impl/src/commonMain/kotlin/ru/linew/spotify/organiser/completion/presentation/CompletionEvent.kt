package ru.linew.spotify.organiser.completion.presentation

internal sealed interface CompletionEvent {
    data object Undo : CompletionEvent
    data object Restart : CompletionEvent
}
