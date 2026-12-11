package ru.linew.spotify.organiser.reviewcore.domain

import ru.linew.spotify.organiser.strings.UiText

class LibraryLoadException(val userMessage: UiText, cause: Throwable? = null) : Exception(cause)
