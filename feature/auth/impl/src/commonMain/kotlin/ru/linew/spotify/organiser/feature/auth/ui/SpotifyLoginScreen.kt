package ru.linew.spotify.organiser.feature.auth.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.linew.spotify.organiser.feature.auth.presentation.LoginState
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.sign_in
import ru.linew.spotify.organiser.strings.signing_in
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.icons.SpotifyIcon
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SpotifyLoginScreen(state: LoginState, onLogin: () -> Unit) {
    val spotifyGreen = Color(0xFF1ED760)

    Box(
        modifier = Modifier.fillMaxSize().loginGlow(spotifyGreen).safeDrawingPadding().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = onLogin,
                enabled = !state.exchanging,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = spotifyGreen,
                    contentColor = Color.Black,
                    disabledContainerColor = Color(0xFF515151),
                    disabledContentColor = Color.White,
                ),
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 15.dp),
            ) {
                SpotifyIcon()
                Spacer(Modifier.width(12.dp))
                Text(
                    if (state.exchanging) Res.string.signing_in.text() else Res.string.sign_in.text(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            state.error?.let {
                Spacer(Modifier.height(16.dp))
                Text(it.text(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Modifier.loginGlow(spotifyGreen: Color): Modifier {
    val motion = rememberInfiniteTransition(label = LoginAnimation.GLOW)
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing)),
        label = LoginAnimation.DRIFT,
    )
    val pulse by motion.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 4_800
                1f at 1_200
                0.55f at 1_950
                0.8f at 2_650
            }
        ),
        label = LoginAnimation.PULSE,
    )

    val surface = MaterialTheme.colorScheme.surface
    val glowColors = remember(surface) {
        listOf(spotifyGreen.copy(alpha = 0.18f).compositeOver(surface), surface)
    }

    return drawBehind {
        val span = size.minDimension
        val drift = Offset(sin(phase) * span * 0.08f, sin(2f * phase) * span * 0.045f)
        drawRect(Brush.radialGradient(glowColors, center + drift, radius = span * (0.68f + 0.08f * pulse)))
    }
}

private object LoginAnimation {
    const val GLOW = "Spotify glow"
    const val DRIFT = "Drift"
    const val PULSE = "Pulse"
}
