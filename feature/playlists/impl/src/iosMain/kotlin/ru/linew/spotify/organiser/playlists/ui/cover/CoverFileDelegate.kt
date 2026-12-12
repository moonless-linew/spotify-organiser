package ru.linew.spotify.organiser.playlists.ui.cover

import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIImage
import platform.darwin.NSObject

internal class CoverFileDelegate(
    private val onImage: (ByteArray) -> Unit,
    private val onError: () -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val path = (didPickDocumentsAtURLs.firstOrNull() as? NSURL)?.path
        val jpeg = path?.let { UIImage.imageWithContentsOfFile(it) }?.coverJpeg()
        if (jpeg == null) onError() else onImage(jpeg)
    }
}
