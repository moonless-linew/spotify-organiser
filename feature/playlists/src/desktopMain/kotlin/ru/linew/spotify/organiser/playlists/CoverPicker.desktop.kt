package ru.linew.spotify.organiser.playlists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    return {
        val chooser = JFileChooser()
        chooser.fileFilter = FileNameExtensionFilter("JPEG, PNG, GIF, BMP", "jpg", "jpeg", "png", "gif", "bmp")
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            scope.launch {
                val image = withContext(Dispatchers.IO) { runCatching { readCoverImage(file) }.getOrNull() }
                if (image == null) onError() else onImage(image)
            }
        }
    }
}
