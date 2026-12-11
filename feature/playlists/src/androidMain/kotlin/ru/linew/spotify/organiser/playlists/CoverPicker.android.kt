package ru.linew.spotify.organiser.playlists

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): (Boolean) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageCallback by rememberUpdatedState(onImage)
    val errorCallback by rememberUpdatedState(onError)
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    fun read(uri: Uri, temp: File? = null) {
        scope.launch {
            try {
                imageCallback(withContext(Dispatchers.IO) { encodeCover(context, uri) })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errorCallback()
            } finally {
                temp?.delete()
            }
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) read(uri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val photo = photoPath?.let(::File)
        photoPath = null
        if (success && photo != null) read(Uri.fromFile(photo), photo) else photo?.delete()
    }
    return { takePhoto ->
        try {
            if (takePhoto) {
                val dir = File(context.cacheDir, "playlist-covers").apply { mkdirs() }
                val photo = File.createTempFile("cover-", ".jpg", dir)
                photoPath = photo.path
                camera.launch(FileProvider.getUriForFile(context, context.packageName + ".covers", photo))
            } else {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        } catch (_: Exception) {
            photoPath?.let { File(it).delete() }
            photoPath = null
            errorCallback()
        }
    }
}

private fun encodeCover(context: Context, uri: Uri): ByteArray {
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
    error("Cover exceeds upload limit")
}
