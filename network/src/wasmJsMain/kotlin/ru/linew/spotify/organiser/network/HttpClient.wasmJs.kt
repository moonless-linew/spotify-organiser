package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js

actual fun platformHttpClient() = HttpClient(Js) { followRedirects = false }
