package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.review.presentation.DeckState
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.import_progress
import ru.linew.spotify.organiser.strings.import_start
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.icons.ShuffleLoadingCards
import kotlin.math.roundToInt

@Composable
internal fun ImportProgress(imported: Int, total: Int, finished: Boolean, openDeck: () -> Unit) {
    val counter = remember { Animatable(0f) }
    LaunchedEffect(imported, finished) {
        counter.animateTo(imported.toFloat(), tween(160, easing = LinearEasing))
        if (finished) {
            withFrameMillis { }
            openDeck()
        }
    }
    val displayed = counter.value.roundToInt().coerceIn(0, imported)
    Column(Modifier.width(IntrinsicSize.Max)) {
        val caption = if (total > 0) {
            Res.string.import_progress.text(displayed.toString(), total.toString())
        } else {
            Res.string.import_start.text()
        }
        Text(caption)
        ReviewProgress(displayed, total, animate = false)
    }
}

@Composable
internal fun ImportingLibrary(state: DeckState): Boolean {
    val loading = state.library.importing && state.library.error == null
    var finishing by remember { mutableStateOf(loading) }
    LaunchedEffect(loading) { if (loading) finishing = true }
    val ready = state.library.error == null && !state.library.refreshing && state.library.imported > 0
    val show = loading || finishing && ready
    if (show) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShuffleLoadingCards()
            Spacer(Modifier.height(12.dp))
            ImportProgress(state.library.imported, state.library.total, !loading) { finishing = false }
        }
    } else {
        LaunchedEffect(Unit) { finishing = false }
    }
    return show
}
