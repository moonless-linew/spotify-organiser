package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.plugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol

fun HttpClient.spotifyWebClient(token: suspend (rejected: String?) -> String): HttpClient {
    val client = config {
        followRedirects = false
        defaultRequest { url(SpotifyEndpoint.BASE_URL) }
    }
    client.plugin(HttpSend).intercept { request ->
        val url = request.url.build()
        require(
            url.protocol == URLProtocol.HTTPS &&
                url.host == SpotifyEndpoint.HOST &&
                url.port == URLProtocol.HTTPS.defaultPort
        ) {
            SpotifyEndpoint.INVALID_URL
        }
        val used = token(null)
        request.setBearer(used)
        val call = execute(request)
        if (call.response.status == HttpStatusCode.Unauthorized) {
            val renewed = token(used)
            if (request.method == HttpMethod.Get || request.method == HttpMethod.Head) {
                request.setBearer(renewed)
                return@intercept execute(request)
            }
        }
        call
    }
    return client
}

private fun HttpRequestBuilder.setBearer(token: String) {
    headers.remove(HttpHeaders.Authorization)
    bearerAuth(token)
}

private object SpotifyEndpoint {
    const val BASE_URL = "https://api.spotify.com/v1/"
    const val HOST = "api.spotify.com"
    const val INVALID_URL = "Expected a Spotify Web API URL"
}
