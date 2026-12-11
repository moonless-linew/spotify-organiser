@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package ru.linew.spotify.organiser.playlists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UIModalPresentationFullScreen
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.posix.memcpy

private const val PERCENT_SCALE = 100.0

internal actual val supportsCoverCamera = true

@Composable
internal actual fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): (Boolean) -> Unit {
    val root = LocalUIViewController.current
    val image by rememberUpdatedState(onImage)
    val error by rememberUpdatedState(onError)
    val delegate = remember { CoverPickerDelegate({ image(it) }, { error() }) }
    val files = remember { CoverFileDelegate({ image(it) }, { error() }) }
    return { camera ->
        val presenter = generateSequence(root) { it.presentedViewController }.last()
        val source = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        if (!camera) {
            val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeImage), asCopy = true)
            picker.delegate = files
            presenter.presentViewController(picker, animated = true, completion = null)
        } else if (UIImagePickerController.isSourceTypeAvailable(source)) {
            val picker = UIImagePickerController()
            picker.sourceType = source
            picker.delegate = delegate
            picker.modalPresentationStyle = UIModalPresentationFullScreen
            presenter.presentViewController(picker, animated = true, completion = null)
        } else {
            error()
        }
    }
}

internal fun UIImage.coverJpeg(): ByteArray? {
    val side = COVER_SIZE.toDouble()
    val rect = size.useContents {
        val scale = side / minOf(width, height)
        CGRectMake((side - width * scale) / 2, (side - height * scale) / 2, width * scale, height * scale)
    }
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(side, side), true, 1.0)
    val square = try {
        drawInRect(rect)
        UIGraphicsGetImageFromCurrentImageContext()
    } finally {
        UIGraphicsEndImageContext()
    } ?: return null
    return square.compressedCover()
}

private fun UIImage.compressedCover(): ByteArray? {
    for (quality in jpegQualities) {
        val data = UIImageJPEGRepresentation(this, quality / PERCENT_SCALE) ?: continue
        val length = data.length.toInt()
        if (length in 1..MAX_COVER_BYTES) {
            return ByteArray(length).also { bytes ->
                bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
            }
        }
    }
    return null
}
