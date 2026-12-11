package ru.linew.spotify.organiser.feature.greetings.ui

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.core.Koin
import ru.linew.spotify.organiser.feature.greetings.presentation.GreetingOpened
import ru.linew.spotify.organiser.feature.greetings.presentation.GreetingStore
import ru.linew.spotify.organiser.ui.components.ScreenColumn

@Composable
fun GreetingsScreen(koin: Koin, platform: String, onOpenDetails: () -> Unit) {
    val store = remember(koin) { koin.get<GreetingStore>() }
    LaunchedEffect(store, platform) { store.accept(GreetingOpened(platform)) }
    val state by store.state.collectAsStateWithLifecycle()
    GreetingContent(state.message, onOpenDetails)
}

@Composable
fun GreetingContent(message: String, onOpenDetails: () -> Unit) {
    ScreenColumn {
        Text(message)
        Button(onClick = onOpenDetails) { Text("View details") }
    }
}
