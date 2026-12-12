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
private val BrowserCacheControl = createClientPlugin(BrowserHttp.PLUGIN) {
    onRequest { request, _ ->
        if (request.headers[HttpHeaders.CacheControl] == BrowserHttp.NO_CACHE) {
            // Spotify allows Authorization in a CORS preflight, but rejects an explicit Cache-Control header.
            request.headers.remove(HttpHeaders.CacheControl)
            request.fetchOptions { cache = BrowserHttp.NO_CACHE.toJsString() }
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
                throw IOException(BrowserHttp.NETWORK_ERROR, failure)
            }
        }
    }
}

private object BrowserHttp {
    const val PLUGIN = "BrowserCacheControl"
    const val NO_CACHE = "no-cache"
    const val NETWORK_ERROR = "Browser network request failed"
}
