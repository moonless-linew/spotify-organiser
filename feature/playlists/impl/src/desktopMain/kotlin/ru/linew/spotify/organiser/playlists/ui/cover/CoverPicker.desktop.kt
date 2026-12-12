package ru.linew.spotify.organiser.playlists.ui.cover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.linew.spotify.organiser.common.runCatchingCancellable
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    return {
        val chooser = JFileChooser()
        chooser.fileFilter = CoverFormats.filter
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            scope.launch {
                val image = runCatchingCancellable {
                    withContext(Dispatchers.IO) { CoverImageReader.read(file) }
                }.getOrNull()

                if (image == null) onError() else onImage(image)
            }
        }
    }
}

private object CoverFormats {
    private const val IMAGE_FORMATS = "JPEG, PNG, GIF, BMP"
    private const val JPG = "jpg"
    private const val JPEG = "jpeg"
    private const val PNG = "png"
    private const val GIF = "gif"
    private const val BMP = "bmp"

    val filter = FileNameExtensionFilter(IMAGE_FORMATS, JPG, JPEG, PNG, GIF, BMP)
}
