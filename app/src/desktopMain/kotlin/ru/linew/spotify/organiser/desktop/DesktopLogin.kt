package ru.linew.spotify.organiser.desktop

import com.sun.net.httpserver.HttpServer
import ru.linew.spotify.organiser.di.AppGraph
import java.awt.Desktop
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URI
import javax.swing.SwingUtilities
import javax.swing.Timer

internal const val DESKTOP_REDIRECT = "http://127.0.0.1:43821/spotify/callback"

private const val LOGIN_TIMEOUT_MS = 600_000

internal class DesktopLogin(private val graph: AppGraph) {
    private var server: HttpServer? = null
    private val timeout = Timer(LOGIN_TIMEOUT_MS) { cancel() }.apply { isRepeats = false }

    fun open(authorize: String) {
        close()
        val redirect = URI(DESKTOP_REDIRECT)
        val state = URI(authorize).rawQuery.split('&').single { it.startsWith("state=") }
        try {
            val listener = HttpServer.create(InetSocketAddress(redirect.host, redirect.port), 0)
            server = listener
            listener.createContext(redirect.path) { exchange ->
                val query = exchange.requestURI.rawQuery.orEmpty()
                val valid = exchange.requestMethod == "GET" && exchange.requestURI.rawPath == redirect.path &&
                    query.split('&').filter { it.startsWith("state=") } == listOf(state)
                val message = if (valid) "Return to Spotify Organiser." else "Invalid sign-in callback."
                val body = message.encodeToByteArray()
                exchange.responseHeaders.set("Cache-Control", "no-store")
                exchange.responseHeaders.set("Referrer-Policy", "no-referrer")
                val status = if (valid) HttpURLConnection.HTTP_OK else HttpURLConnection.HTTP_BAD_REQUEST
                exchange.sendResponseHeaders(status, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
                if (valid) {
                    SwingUtilities.invokeLater {
                        if (server === listener) {
                            close()
                            graph.finishSpotifyLogin("$DESKTOP_REDIRECT?$query")
                        }
                    }
                }
            }
            listener.start()
            timeout.start()
            Desktop.getDesktop().browse(URI(authorize))
        } catch (_: Exception) {
            cancel()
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
}
