@file:Suppress("MagicNumber") // Material palette values are expressed as ARGB literals.

package ru.linew.spotify.organiser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val lightReview = lightColorScheme(
    primary = Color(0xff225d37), onPrimary = Color.White,
    primaryContainer = Color(0xffb6eaa8), onPrimaryContainer = Color(0xff192219),
    surface = Color(0xfff4f5ef), onSurface = Color(0xff16271e),
    onSurfaceVariant = Color(0xff495f50), outline = Color(0xff879f8c),
    outlineVariant = Color(0xffc3cfc2), secondaryContainer = Color(0xffafc5ab),
    onSecondaryContainer = Color(0xff16271e), surfaceContainerHigh = Color.White,
    surfaceContainerLow = Color(0xfffffef9), surfaceContainerHighest = Color(0xffe1eddc)
)

private val darkReview = darkColorScheme(
    primary = Color(0xffb8f9ad), onPrimary = Color(0xff192219),
    primaryContainer = Color(0xff526657), onPrimaryContainer = Color(0xfff5f2e6),
    surface = Color(0xff111815), onSurface = Color(0xfff5f2e6),
    onSurfaceVariant = Color(0xffaabaaf), outline = Color(0xff526657),
    outlineVariant = Color(0xff37443d), secondaryContainer = Color(0xff526657),
    onSecondaryContainer = Color(0xfff5f2e6), surfaceContainerHigh = Color(0xff27352c),
    surfaceContainerLow = Color(0xff1e2823), surfaceContainerHighest = Color(0xff33483b)
)

@Composable
fun ReviewTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkReview else lightReview,
        typography = MaterialTheme.typography,
        content = content
    )
}
