package ru.linew.spotify.organiser.feature.details.di

import org.koin.dsl.module
import ru.linew.spotify.organiser.feature.details.presentation.DetailsStore

val detailsModule = module {
    factory { DetailsStore() }
}
