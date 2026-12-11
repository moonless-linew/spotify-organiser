package ru.linew.spotify.organiser.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.import_progress
import ru.linew.spotify.organiser.strings.import_start
import ru.linew.spotify.organiser.strings.text

@Composable
internal fun ImportProgress(imported: Int, total: Int) {
    var displayed by remember { mutableIntStateOf(0) }
    LaunchedEffect(imported) {
        displayed = minOf(displayed, imported)
        while (displayed < imported) {
            withFrameMillis { displayed++ }
        }
    }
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
