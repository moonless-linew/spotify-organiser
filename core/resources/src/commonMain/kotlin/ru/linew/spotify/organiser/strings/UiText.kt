package ru.linew.spotify.organiser.strings

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

sealed interface UiText

@Composable
fun StringResource.text(vararg arguments: Any): String = stringResource(this, *arguments)

@Composable
fun UiText.text(): String = when (this) {
    is ResourceText -> if (argument == null) key.text() else key.text(argument)
    is LiteralText -> value
}
