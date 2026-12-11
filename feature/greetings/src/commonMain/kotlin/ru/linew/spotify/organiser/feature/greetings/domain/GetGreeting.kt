package ru.linew.spotify.organiser.feature.greetings.domain

internal class GetGreeting {
    operator fun invoke(platform: String): String = "Hello $platform!"
}
