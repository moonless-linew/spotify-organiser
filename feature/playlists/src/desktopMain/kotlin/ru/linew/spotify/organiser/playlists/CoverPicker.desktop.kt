package ru.linew.spotify.organiser.playlists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.linew.spotify.organiser.playlists.assets.Res
import java.awt.Desktop
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URI
import java.util.Base64
import java.util.UUID
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.Timer
import javax.swing.filechooser.FileNameExtensionFilter

private const val PICKER_TIMEOUT_MS = 300_000
private const val MAX_BASE64_BYTES = ((MAX_COVER_BYTES + 2) / 3) * 4

private class CoverWindow {
    private var server: HttpServer? = null
    private val timeout = Timer(PICKER_TIMEOUT_MS) { close() }.apply { isRepeats = false }

    fun open(html: ByteArray, camera: Boolean, done: (String) -> Unit) {
        close()
        val listener = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server = listener
        val origin = "http://127.0.0.1:${listener.address.port}"
        val path = "/cover/${UUID.randomUUID()}"
        listener.createContext(path) { exchange ->
            exchange.use {
                when {
                    it.requestURI.path != path -> it.sendResponseHeaders(HttpURLConnection.HTTP_NOT_FOUND, -1)
                    it.requestMethod == "GET" -> it.page(html)
                    it.requestMethod == "POST" && it.requestHeaders.getFirst("Origin") == origin -> {
                        val bytes = it.requestBody.readNBytes(MAX_BASE64_BYTES + 1)
                        it.sendResponseHeaders(HttpURLConnection.HTTP_NO_CONTENT, -1)
                        SwingUtilities.invokeLater {
                            if (server === listener) {
                                close()
                                done(if (bytes.size <= MAX_BASE64_BYTES) bytes.decodeToString() else "error")
                            }
                        }
                    }
                    else -> it.sendResponseHeaders(HttpURLConnection.HTTP_FORBIDDEN, -1)
                }
            }
        }
        listener.start()
        timeout.start()
        Desktop.getDesktop().browse(URI(origin + path + if (camera) "#camera" else ""))
    }

    private fun HttpExchange.page(html: ByteArray) {
        responseHeaders.set("Content-Type", "text/html; charset=utf-8")
        responseHeaders.set("Cache-Control", "no-store")
        responseHeaders.set("Referrer-Policy", "no-referrer")
        sendResponseHeaders(HttpURLConnection.HTTP_OK, html.size.toLong())
        responseBody.write(html)
    }

    fun close() {
        timeout.stop()
        server?.stop(0)
        server = null
    }
}

internal actual val supportsCoverCamera = true

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): (camera: Boolean) -> Unit {
    val scope = rememberCoroutineScope()
    val window = remember { CoverWindow() }
    val html = produceState(byteArrayOf()) { value = Res.readBytes("files/cover.html") }
    DisposableEffect(window) { onDispose(window::close) }
    return pick@{ camera ->
        if (!camera) {
            val chooser = JFileChooser()
            chooser.fileFilter = FileNameExtensionFilter("JPEG, PNG, GIF, BMP", "jpg", "jpeg", "png", "gif", "bmp")
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                val file = chooser.selectedFile
                scope.launch {
                    val image = withContext(Dispatchers.IO) { runCatching { readCoverImage(file) }.getOrNull() }
                    if (image == null) onError() else onImage(image)
                }
            }
            return@pick
        }
        runCatching {
            check(html.value.isNotEmpty())
            window.open(html.value, camera) { result ->
                when (result) {
                    "cancel" -> Unit
                    "error" -> onError()
                    else -> runCatching { Base64.getDecoder().decode(result) }.fold(onImage) { onError() }
                }
            }
        }.onFailure {
            window.close()
            onError()
        }
    }
}
