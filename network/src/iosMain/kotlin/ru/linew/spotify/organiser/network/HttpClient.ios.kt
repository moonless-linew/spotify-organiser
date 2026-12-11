package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

actual fun platformHttpClient() = HttpClient(Darwin) {
    followRedirects = false
    engine { configureSession { setURLCache(null) } }
}
