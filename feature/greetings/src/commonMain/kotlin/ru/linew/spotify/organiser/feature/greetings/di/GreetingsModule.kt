package ru.linew.spotify.organiser.feature.greetings.di

import org.koin.dsl.module
import ru.linew.spotify.organiser.feature.greetings.domain.GetGreeting
import ru.linew.spotify.organiser.feature.greetings.presentation.GreetingStore

val greetingsModule = module {
    single { GetGreeting() }
    factory { GreetingStore(get()) }
}
