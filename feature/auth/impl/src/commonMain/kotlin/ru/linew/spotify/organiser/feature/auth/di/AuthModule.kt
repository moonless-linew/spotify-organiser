package ru.linew.spotify.organiser.feature.auth.di

import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore.Companion.REDIRECT_URI
import ru.linew.spotify.organiser.feature.auth.SpotifyConfig
import ru.linew.spotify.organiser.feature.auth.data.DefaultSpotifyAuthStore
import ru.linew.spotify.organiser.feature.auth.data.SpotifyRegistration

fun authModule(
    read: suspend () -> String?,
    write: suspend (String?) -> Unit,
    redirectUri: String = REDIRECT_URI,
) = module {
    single {
        val registration = SpotifyRegistration(SpotifyConfig.CLIENT_ID, redirectUri)
        DefaultSpotifyAuthStore(registration, get(), read, write)
    } onClose { it?.close() } bind SpotifyAuthStore::class
}
