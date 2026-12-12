package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.Image
import coil3.compose.LocalPlatformContext
import coil3.compose.asPainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import ru.linew.spotify.organiser.review.presentation.DeckState.Companion.ASSET_PREFIX
import ru.linew.spotify.organiser.review.presentation.DeckState.Companion.COVER_TAG_PREFIX
import ru.linew.spotify.organiser.review.presentation.DeckState.Companion.DETAIL_SEPARATOR
import ru.linew.spotify.organiser.review.resources.Res
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.ui.components.CoverImage

private const val BLACK_TEXT_LIGHTNESS = 80f
private const val SAMPLE_WIDTH = 32
private const val SAMPLE_HEIGHT = 31

internal expect fun ImageRequest.Builder.readableCover(): ImageRequest.Builder

@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun TrackCard(
    track: Track,
    modifier: Modifier,
    contentEffect: Modifier,
    compact: Boolean,
    overlay: @Composable BoxScope.() -> Unit
) {
    val context = LocalPlatformContext.current
    val source = remember(track.coverUrl, track.sampleCover) {
        track.coverUrl ?: track.sampleCover?.let { Res.getUri(ASSET_PREFIX + it) }
    }
    val request = remember(context, source) {
        ImageRequest.Builder(context).data(source).crossfade(220).readableCover().build()
    }

    var image by remember(request) { mutableStateOf<Image?>(null) }
    val edge by produceState<Color?>(null, image) {
        val loaded = image
        value = loaded?.let {
            withContext(Dispatchers.Default) { sampleCoverEdge(it.asPainter(context)) }
        }
    }
    val background by animateColorAsState(edge ?: MaterialTheme.colorScheme.surfaceContainerHigh, tween(200))

    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = background,
        contentColor = cardTextColor(background),
        shadowElevation = 4.dp
    ) {
        val artwork: @Composable (Modifier) -> Unit = { artworkModifier ->
            Box(artworkModifier.aspectRatio(1.04f).clip(RoundedCornerShape(14.dp))) {
                CoverImage(
                    if (source == null) null else request,
                    Modifier.fillMaxSize().testTag(COVER_TAG_PREFIX + track.id),
                    noteSize = 40.dp
                ) { image = it }
                overlay()
            }
        }

        if (compact) {
            Row(contentEffect.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { artwork(Modifier.fillMaxWidth(.86f)) }
                Column(Modifier.weight(1f).padding(start = 24.dp)) { TrackCaption(track, compact) }
            }
        } else {
            Column(contentEffect.padding(10.dp)) {
                artwork(Modifier.fillMaxWidth())
                TrackCaption(track, compact)
            }
        }
    }
}

@Composable
private fun TrackCaption(track: Track, compact: Boolean) {
    Text(
        track.title,
        Modifier.padding(start = 6.dp, top = 8.dp),
        style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        maxLines = if (compact) 2 else 3,
        overflow = TextOverflow.Ellipsis
    )

    val details = listOfNotNull(track.artist, track.duration, track.genre?.takeIf { it.isNotBlank() })
    Text(
        details.filter(String::isNotBlank).joinToString(DETAIL_SEPARATOR),
        Modifier.padding(start = 6.dp, bottom = 5.dp),
        maxLines = if (compact) 2 else 3,
        overflow = TextOverflow.Ellipsis
    )
}

/** Sample the visible crop, ignoring fully transparent pixels and the center of the cover. */
private fun sampleCoverEdge(painter: Painter): Color? {
    val width = SAMPLE_WIDTH
    val height = SAMPLE_HEIGHT
    val bitmap = ImageBitmap(width, height)
    val size = Size(width.toFloat(), height.toFloat())
    val intrinsic = painter.intrinsicSize
    if (intrinsic.width <= 0 || intrinsic.height <= 0) return null
    val scale = maxOf(size.width / intrinsic.width, size.height / intrinsic.height)
    val crop = intrinsic * scale
    val canvas = Canvas(bitmap)
    canvas.translate((size.width - crop.width) / 2, (size.height - crop.height) / 2)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, crop) {
        with(painter) { draw(crop) }
    }
    val pixels = bitmap.toPixelMap()
    var red = 0f
    var green = 0f
    var blue = 0f
    var weight = 0f
    for (y in 0 until height) for (x in 0 until width) {
        if (x in 2 until width - 2 && y in 2 until height - 2) continue
        val color = pixels[x, y]
        red += color.red * color.alpha
        green += color.green * color.alpha
        blue += color.blue * color.alpha
        weight += color.alpha
    }
    return if (weight == 0f) null else Color(red / weight, green / weight, blue / weight)
}

internal fun cardTextColor(background: Color): Color {
    val lightness = background.convert(ColorSpaces.CieLab).component1()
    return if (lightness >= BLACK_TEXT_LIGHTNESS) Color.Black else Color.White
}
