@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.linew.spotify.organiser.playlists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import ru.linew.spotify.organiser.playlists.assets.Res
import kotlin.io.encoding.Base64

@JsFun(
    """(html, camera, done) => {
    const blob = URL.createObjectURL(new Blob([html], {type:'text/html'}));
    const popup = window.open(blob + (camera ? '#camera' : ''), '_blank', 'popup,width=600,height=640');
    if (!popup) { URL.revokeObjectURL(blob); done('error'); return; }
    function clean() { window.removeEventListener('message', message); clearInterval(timer); URL.revokeObjectURL(blob); }
    function message(event) {
        if (event.source !== popup || event.origin !== location.origin || typeof event.data?.organiserCover !== 'string') return;
        clean(); done(event.data.organiserCover);
    }
    const timer = setInterval(() => { if (popup.closed) clean(); }, 500);
    window.addEventListener('message', message);
}"""
)
private external fun pickCover(html: String, camera: Boolean, done: (String) -> Unit)

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): (camera: Boolean) -> Unit {
    val html = produceState("") { value = Res.readBytes("files/cover.html").decodeToString() }
    return { camera ->
        if (html.value.isEmpty()) {
            onError()
        } else {
            pickCover(html.value, camera) { result ->
                when (result) {
                    "cancel" -> Unit
                    "error" -> onError()
                    else -> onImage(Base64.decode(result))
                }
            }
        }
    }
}
