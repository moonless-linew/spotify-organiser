package ru.linew.spotify.organiser.feature.details.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.core.Koin
import ru.linew.spotify.organiser.feature.details.presentation.DetailsOpened
import ru.linew.spotify.organiser.feature.details.presentation.DetailsStore
import ru.linew.spotify.organiser.ui.components.ScreenColumn

@Composable
fun DetailsScreen(koin: Koin, platform: String, onBack: () -> Unit) {
    val store = remember(koin) { koin.get<DetailsStore>() }
    LaunchedEffect(store, platform) { store.accept(DetailsOpened(platform)) }
    val state by store.state.collectAsStateWithLifecycle()
    DetailsContent(state.platform, onBack)
}

@Composable
fun DetailsContent(platform: String, onBack: () -> Unit) {
    ScreenColumn {
        Text("Greeting details", style = MaterialTheme.typography.headlineSmall)
        Text("Platform: $platform")
        TextButton(onClick = onBack) { Text("Back") }
    }
}
