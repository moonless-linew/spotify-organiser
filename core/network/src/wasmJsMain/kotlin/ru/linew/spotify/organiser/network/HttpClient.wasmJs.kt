package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.engine.js.JsError
import io.ktor.client.fetchOptions
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.HttpHeaders
import kotlinx.io.IOException

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private val BrowserCacheControl = createClientPlugin("BrowserCacheControl") {
    onRequest { request, _ ->
        if (request.headers[HttpHeaders.CacheControl] == "no-cache") {
            // Spotify allows Authorization in a CORS preflight, but rejects an explicit Cache-Control header.
            request.headers.remove(HttpHeaders.CacheControl)
            request.fetchOptions { cache = "no-cache".toJsString() }
        }
    }
}

actual fun platformHttpClient() = HttpClient(Js) {
    followRedirects = false
    install(BrowserCacheControl)
    HttpResponseValidator {
        handleResponseExceptionWithRequest { failure, _ ->
            // Ktor/Wasm reports a rejected fetch as an Error with a JsError cause.
            if (failure is Error && failure.cause is JsError) {
                throw IOException("Browser network request failed", failure)
            }
        }
    }
}
