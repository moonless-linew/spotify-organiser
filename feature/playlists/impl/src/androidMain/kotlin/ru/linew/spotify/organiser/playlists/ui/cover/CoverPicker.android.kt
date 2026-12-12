package ru.linew.spotify.organiser.playlists.ui.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.common.tryCatching
import java.io.ByteArrayOutputStream

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageCallback by rememberUpdatedState(onImage)
    val errorCallback by rememberUpdatedState(onError)

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatchingCancellable {
                    imageCallback(withContext(Dispatchers.IO) { CoverEncoder.encode(context, uri) })
                }.onFailure {
                    errorCallback()
                }
            }
        }
    }

    return {
        tryCatching {
            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            errorCallback()
        }
    }
}

private object CoverEncoder {
    fun encode(context: Context, uri: Uri): ByteArray {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = (COVER_SIZE * 2f / maxOf(info.size.width, info.size.height)).coerceAtMost(1f)
            decoder.setTargetSize(
                (info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1)
            )
        }

        val side = minOf(bitmap.width, bitmap.height)
        val crop = Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
        val image = Bitmap.createScaledBitmap(crop, COVER_SIZE, COVER_SIZE, true)

        for (quality in jpegQualities) {
            val bytes = ByteArrayOutputStream()
            check(image.compress(Bitmap.CompressFormat.JPEG, quality, bytes))
            if (bytes.size() <= MAX_COVER_BYTES) return bytes.toByteArray()
        }
        error(COVER_TOO_LARGE)
    }

    private const val COVER_TOO_LARGE = "Cover exceeds upload limit"
}
