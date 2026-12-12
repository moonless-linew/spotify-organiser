package ru.linew.spotify.organiser.settings.presentation

internal sealed interface SettingsEvent {
    data object Reset : SettingsEvent
}
