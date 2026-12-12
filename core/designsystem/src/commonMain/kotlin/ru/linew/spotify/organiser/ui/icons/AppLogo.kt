package ru.linew.spotify.organiser.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import ru.linew.spotify.organiser.ui.assets.Res
import ru.linew.spotify.organiser.ui.assets.stack_vinyl

@Composable
fun appLogoPainter() = painterResource(Res.drawable.stack_vinyl)

@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Image(appLogoPainter(), contentDescription = null, modifier.size(40.dp))
}
