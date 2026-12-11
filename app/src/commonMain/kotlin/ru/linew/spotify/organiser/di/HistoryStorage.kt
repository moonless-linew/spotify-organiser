package ru.linew.spotify.organiser.di

class HistoryStorage(val read: (String) -> String?, val save: (String, String) -> Unit)
