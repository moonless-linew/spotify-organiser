package ru.linew.spotify.organiser.desktop

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import ru.linew.spotify.organiser.common.tryCatching
import ru.linew.spotify.organiser.di.AppGraph
import java.awt.Desktop
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URI
import javax.swing.SwingUtilities
import javax.swing.Timer

internal class DesktopLogin(private val graph: AppGraph) {
    private var server: HttpServer? = null
    private val timeout = Timer(LOGIN_TIMEOUT_MS) { cancel() }.apply { isRepeats = false }

    fun open(authorize: String) {
        close()
        val redirect = URI(DESKTOP_REDIRECT)
        val state = URI(authorize).rawQuery.split('&').single { it.startsWith(STATE_PREFIX) }

        tryCatching {
            val listener = HttpServer.create(InetSocketAddress(redirect.host, redirect.port), 0)
            server = listener
            listener.createContext(redirect.path) { exchange ->
                handleCallback(exchange, redirect, state, listener)
            }

            listener.start()
            timeout.start()
            Desktop.getDesktop().browse(URI(authorize))
        }.onFailure {
            cancel()
        }
    }

    private fun handleCallback(exchange: HttpExchange, redirect: URI, state: String, listener: HttpServer) {
        val query = exchange.requestURI.rawQuery.orEmpty()
        val valid = exchange.requestMethod == GET && exchange.requestURI.rawPath == redirect.path &&
            query.split('&').filter { it.startsWith(STATE_PREFIX) } == listOf(state)

        val message = if (valid) SUCCESS_MESSAGE else INVALID_MESSAGE
        val body = message.encodeToByteArray()
        exchange.responseHeaders.set(CACHE_CONTROL, NO_STORE)
        exchange.responseHeaders.set(REFERRER_POLICY, NO_REFERRER)
        val status = if (valid) HttpURLConnection.HTTP_OK else HttpURLConnection.HTTP_BAD_REQUEST
        exchange.sendResponseHeaders(status, body.size.toLong())
        exchange.responseBody.use { it.write(body) }

        if (valid) {
            SwingUtilities.invokeLater {
                if (server === listener) {
                    close()
                    graph.finishSpotifyLogin(DESKTOP_REDIRECT + '?' + query)
                }
            }
        }
    }

    private fun cancel() {
        close()
        graph.spotifyBrowserClosed()
    }

    fun close() {
        timeout.stop()
        server?.stop(0)
        server = null
    }

    companion object {
        const val DESKTOP_REDIRECT = "http://127.0.0.1:43821/spotify/callback"

        private const val LOGIN_TIMEOUT_MS = 600_000
        private const val STATE_PREFIX = "state="
        private const val GET = "GET"
        private const val SUCCESS_MESSAGE = "Return to Spotify Organiser."
        private const val INVALID_MESSAGE = "Invalid sign-in callback."
        private const val CACHE_CONTROL = "Cache-Control"
        private const val REFERRER_POLICY = "Referrer-Policy"
        private const val NO_STORE = "no-store"
        private const val NO_REFERRER = "no-referrer"
    }
}
