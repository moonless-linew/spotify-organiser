package ru.linew.spotify.organiser.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.Image
import coil3.compose.AsyncImage
import ru.linew.spotify.organiser.ui.icons.MusicNoteIcon

@Composable
fun CoverImage(model: Any?, modifier: Modifier, noteSize: Dp = 24.dp, onLoaded: (Image) -> Unit = {}) {
    var loading by remember(model) { mutableStateOf(model != null) }
    var missing by remember(model) { mutableStateOf(model == null) }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (loading) CoverShimmer()
        if (missing) MusicNoteIcon(Modifier.size(noteSize), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        if (model != null) {
            AsyncImage(
                model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onLoading = {
                    loading = true
                    missing = false
                },
                onSuccess = {
                    loading = false
                    missing = false
                    onLoaded(it.result.image)
                },
                onError = {
                    loading = false
                    missing = true
                },
            )
        }
    }
}

@Composable
private fun CoverShimmer() {
    val phase = rememberInfiniteTransition(label = CoverAnimation.LOADING).animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = CoverAnimation.HIGHLIGHT,
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val band = listOf(base, MaterialTheme.colorScheme.secondaryContainer, base)
    Canvas(Modifier.fillMaxSize()) {
        val width = size.width
        if (width > 0f) {
            val x = width * (2f * phase.value - 1f)
            drawRect(Brush.linearGradient(band, Offset(x, 0f), Offset(x + width, size.height * .25f)))
        }
    }
}

private object CoverAnimation {
    const val LOADING = "Cover loading"
    const val HIGHLIGHT = "Cover highlight"
}
