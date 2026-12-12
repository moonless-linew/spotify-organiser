package ru.linew.spotify.organiser.review.ui.components

import coil3.request.ImageRequest
import coil3.request.allowHardware

internal actual fun ImageRequest.Builder.readableCover(): ImageRequest.Builder = allowHardware(false)
