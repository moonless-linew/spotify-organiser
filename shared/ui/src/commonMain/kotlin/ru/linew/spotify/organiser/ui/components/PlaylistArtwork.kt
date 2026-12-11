package ru.linew.spotify.organiser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.linew.spotify.organiser.ui.icons.MusicNoteIcon

@Composable
fun PlaylistArtwork(model: Any?, size: Dp = 48.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        MusicNoteIcon(tint = MaterialTheme.colorScheme.onSecondaryContainer)
        if (model != null) {
            AsyncImage(
                model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}
