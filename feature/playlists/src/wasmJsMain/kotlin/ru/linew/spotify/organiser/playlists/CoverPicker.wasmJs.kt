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

@JsFun(
    """(done) => {
    const input = document.createElement('input');
    input.type = 'file'; input.accept = 'image/*';
    input.oncancel = () => done('cancel');
    input.onchange = async () => {
        try {
            const image = await createImageBitmap(input.files[0]);
            const canvas = document.createElement('canvas');
            canvas.width = canvas.height = 512;
            try {
                const side = Math.min(image.width, image.height);
                canvas.getContext('2d').drawImage(image, (image.width-side)/2, (image.height-side)/2, side, side, 0, 0, 512, 512);
            } finally { image.close(); }
            for (let quality = 90; quality >= 20; quality -= 10) {
                const jpeg = canvas.toDataURL('image/jpeg', quality/100).split(',')[1];
                if (jpeg.length <= 262144) { done(jpeg); return; }
            }
        } catch {}
        done('error');
    };
    input.click();
}"""
)
private external fun pickFile(done: (String) -> Unit)

internal actual val supportsCoverCamera = true

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): (camera: Boolean) -> Unit {
    val html = produceState("") { value = Res.readBytes("files/cover.html").decodeToString() }
    return { camera ->
        val done: (String) -> Unit = { result ->
            when (result) {
                "cancel" -> Unit
                "error" -> onError()
                else -> onImage(Base64.decode(result))
            }
        }
        when {
            !camera -> pickFile(done)
            html.value.isEmpty() -> onError()
            else -> pickCover(html.value, camera, done)
        }
    }
}
