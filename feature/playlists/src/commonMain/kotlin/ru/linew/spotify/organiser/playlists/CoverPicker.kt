package ru.linew.spotify.organiser.playlists

import androidx.compose.runtime.Composable

internal const val MAX_COVER_BYTES = 192 * 1024
internal const val COVER_SIZE = 512

internal expect val supportsCoverCamera: Boolean

@Composable
internal expect fun rememberCoverPicker(onImage: (ByteArray) -> Unit, onError: () -> Unit): (camera: Boolean) -> Unit

private const val MAX_JPEG_QUALITY = 90
private const val MIN_JPEG_QUALITY = 20
private const val JPEG_QUALITY_STEP = 10
internal val jpegQualities = MAX_JPEG_QUALITY downTo MIN_JPEG_QUALITY step JPEG_QUALITY_STEP
