package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.common.tryCatching
import ru.linew.spotify.organiser.review.presentation.PlaybackState
import ru.linew.spotify.organiser.reviewcore.domain.Track
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.UiText
import ru.linew.spotify.organiser.strings.back
import ru.linew.spotify.organiser.strings.open_track
import ru.linew.spotify.organiser.strings.open_track_failed
import ru.linew.spotify.organiser.strings.pause_connect
import ru.linew.spotify.organiser.strings.play_connect
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.icons.PauseIcon
import ru.linew.spotify.organiser.ui.icons.PlayIcon
import ru.linew.spotify.organiser.ui.icons.SpotifyIcon

@Composable
internal fun OpenTrackButton(track: Track, interactive: Boolean, modifier: Modifier) {
    val opener = LocalUriHandler.current
    var error by remember(track.id) { mutableStateOf<UiText?>(null) }
    PlaybackButton(Res.string.open_track.text(), interactive && track.hasSpotifyLink, modifier, {
        tryCatching {
            opener.openUri(track.spotifyUrl)
        }.onFailure {
            error = ResourceText(Res.string.open_track_failed)
        }
    }) { SpotifyIcon() }
    error?.let { PlaybackErrorDialog(it) { error = null } }
}

@Composable
internal fun TrackPlaybackButton(
    track: Track,
    playback: PlaybackState,
    interactive: Boolean,
    play: (Track, Boolean) -> Unit
) {
    val playing = playback.playingId == track.id
    val label = if (playing) Res.string.pause_connect else Res.string.play_connect
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        PlaybackButton(
            label.text(),
            interactive && track.hasSpotifyLink && playback.available && playback.pendingId == null,
            Modifier,
            { play(track, !playing) }
        ) {
            if (playback.pendingId == track.id) {
                CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
            } else if (playing) {
                PauseIcon()
            } else {
                PlayIcon()
            }
        }
    }
}

@Composable
internal fun PlaybackErrorDialog(message: UiText, dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        text = { Text(message.text()) },
        confirmButton = { TextButton(dismiss) { Text(Res.string.back.text()) } },
    )
}

@Composable
private fun PlaybackButton(
    label: String,
    enabled: Boolean,
    modifier: Modifier,
    click: () -> Unit,
    icon: @Composable () -> Unit
) {
    val target = if (enabled) Modifier.clickable(role = Role.Button, onClick = click) else Modifier
    Surface(
        modifier.size(48.dp).clip(CircleShape).then(target).semantics {
            contentDescription = label
            if (!enabled) disabled()
        },
        shape = CircleShape,
        color = Color.Black.copy(alpha = .72f),
        contentColor = Color.White.copy(alpha = if (enabled) 1f else .62f),
    ) { Box(contentAlignment = Alignment.Center) { icon() } }
}
