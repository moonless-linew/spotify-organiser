@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.linew.spotify.organiser.playlists.ui.cover

import androidx.compose.runtime.Composable
import kotlin.io.encoding.Base64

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

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): () -> Unit {
    return {
        pickFile { result ->
            when (result) {
                PickerResult.CANCELLED -> Unit
                PickerResult.ERROR -> onError()
                else -> onImage(Base64.decode(result))
            }
        }
    }
}

private object PickerResult {
    const val CANCELLED = "cancel"
    const val ERROR = "error"
}
