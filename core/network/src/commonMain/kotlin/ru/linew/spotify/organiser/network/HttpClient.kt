package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient

expect fun platformHttpClient(): HttpClient
