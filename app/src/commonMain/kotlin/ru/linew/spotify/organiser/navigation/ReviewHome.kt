package ru.linew.spotify.organiser.navigation

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.assignment.AssignmentScreen
import ru.linew.spotify.organiser.assignment.AssignmentViewModel
import ru.linew.spotify.organiser.completion.CompletionScreen
import ru.linew.spotify.organiser.completion.CompletionViewModel
import ru.linew.spotify.organiser.gestures.GesturesScreen
import ru.linew.spotify.organiser.gestures.GesturesViewModel
import ru.linew.spotify.organiser.playlists.PlaylistsScreen
import ru.linew.spotify.organiser.playlists.PlaylistsViewModel
import ru.linew.spotify.organiser.review.ReviewScreen
import ru.linew.spotify.organiser.review.ReviewViewModel
import ru.linew.spotify.organiser.reviewcore.domain.Direction
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.CancelSelection
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.settings.SettingsScreen
import ru.linew.spotify.organiser.settings.SettingsViewModel
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.gestures
import ru.linew.spotify.organiser.strings.menu
import ru.linew.spotify.organiser.strings.playlists
import ru.linew.spotify.organiser.strings.review
import ru.linew.spotify.organiser.strings.settings
import ru.linew.spotify.organiser.strings.sign_out
import ru.linew.spotify.organiser.strings.sign_out_failed
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.components.safeHorizontalPadding
import ru.linew.spotify.organiser.ui.icons.AppLogo
import ru.linew.spotify.organiser.ui.icons.DrawerGlyph
import ru.linew.spotify.organiser.ui.icons.DrawerIcon
import ru.linew.spotify.organiser.ui.icons.MenuIcon
import ru.linew.spotify.organiser.ui.theme.ReviewTheme

private enum class Destination(val title: org.jetbrains.compose.resources.StringResource, val icon: DrawerIcon) {
    Review(
        Res.string.review,
        DrawerIcon.Review
    ), Gestures(Res.string.gestures, DrawerIcon.Gestures), Playlists(Res.string.playlists, DrawerIcon.Playlists),
    Settings(Res.string.settings, DrawerIcon.Settings)
}

@Composable
fun ReviewHome(store: ReviewStore, player: TrackPlayer? = null, signOut: (suspend () -> Boolean)? = null) {
    ReviewTheme { ReviewNavigation(store, player, signOut) }
}

@Composable
private fun ReviewNavigation(store: ReviewStore, player: TrackPlayer?, signOut: (suspend () -> Boolean)?) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val current = Destination.entries.firstOrNull { it.name == route }
        ?: Destination.Review
    val menuLabel = Res.string.menu.text()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    fun navigate(destination: Destination) {
        nav.navigate(destination.name) {
            popUpTo(Destination.Review.name)
            launchSingleTop = true
        }
    }
    ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = drawer.isOpen, drawerContent = {
        ModalDrawerSheet(
            modifier = Modifier.widthIn(max = 320.dp),
            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical),
        ) {
            ReviewDrawer(
                current,
                drawer.currentValue == DrawerValue.Open,
                signOut,
                { scope.launch { drawer.close() } }
            ) {
                scope.launch {
                    drawer.close()
                    navigate(it)
                }
            }
        }
    }) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))) {
                Row(
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    ).fillMaxWidth().height(58.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton({
                        store.dispatch(CancelSelection)
                        scope.launch { drawer.open() }
                    }, modifier = Modifier.semantics { contentDescription = menuLabel }) {
                        MenuIcon()
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        current.title.text(),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider()
                ReviewDestinations(store, player, nav)
            }
        }
    }
}

@Composable
private fun ReviewDrawer(
    current: Destination,
    open: Boolean,
    signOut: (suspend () -> Boolean)?,
    close: () -> Unit,
    navigate: (Destination) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var signOutFailed by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().safeHorizontalPadding().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Spotify Organiser", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            AppLogo()
        }
        Destination.entries.forEach { destination ->
            DrawerItem(
                destination.title.text(),
                destination.icon,
                open,
                current == destination
            ) { navigate(destination) }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        DrawerItem("GitHub", DrawerIcon.ExternalLink, open) {
            uriHandler.openUri("https://github.com/moonless-linew/spotify-organiser")
            close()
        }
        if (signOut != null) {
            DrawerItem(Res.string.sign_out.text(), DrawerIcon.SignOut, open) {
                if (!signingOut) {
                    signingOut = true
                    scope.launch {
                        try {
                            signOutFailed = !signOut()
                        } finally {
                            signingOut = false
                        }
                    }
                }
            }
        }
        if (signOutFailed) {
            Text(
                Res.string.sign_out_failed.text(),
                Modifier.padding(horizontal = 24.dp),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun DrawerItem(label: String, icon: DrawerIcon, open: Boolean, selected: Boolean = false, click: () -> Unit) {
    val hover = remember { MutableInteractionSource() }
    var replay by remember { mutableIntStateOf(0) }
    LaunchedEffect(hover) {
        hover.interactions.collect { if (it is HoverInteraction.Enter) replay++ }
    }
    NavigationDrawerItem(
        label = { Text(label) },
        selected = selected,
        icon = { DrawerGlyph(icon, open, replay) },
        modifier = Modifier.safeHorizontalPadding().padding(horizontal = 12.dp).hoverable(hover),
        onClick = click
    )
}

@Composable
private fun GestureSettings(store: ReviewStore) {
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val gestures = viewModel { GesturesViewModel(store) }
    val settings by gestures.settings.collectAsStateWithLifecycle()
    GesturesScreen(settings, { editing = it.name }, gestures::toggle)
    editing?.let { name ->
        val direction = Direction.valueOf(name)
        val model = viewModel(key = name) { AssignmentViewModel(direction, store) }
        val state by model.state.collectAsStateWithLifecycle()
        AssignmentScreen(direction, state, model::retry, { editing = null }) {
            model.assign(it)
            editing = null
        }
    }
}

@Composable
private fun ReviewDestinations(store: ReviewStore, player: TrackPlayer?, nav: androidx.navigation.NavHostController) {
    NavHost(nav, startDestination = Destination.Review.name, modifier = Modifier.fillMaxSize()) {
        composable(Destination.Review.name) {
            val model = viewModel { ReviewViewModel(store, player) }
            val state by model.state.collectAsStateWithLifecycle()
            val owner = LocalLifecycleOwner.current
            if (state.track != null && player != null) {
                LaunchedEffect(owner, model) {
                    owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { model.observePlayback() }
                }
            }
            Box(Modifier.fillMaxSize().safeHorizontalPadding()) {
                val playback by model.playback.collectAsStateWithLifecycle()
                ReviewScreen(
                    state,
                    model::dispatch,
                    playback,
                    model::setPlaying,
                    model::dismissPlaybackError
                ) { animateUndo ->
                    val completion = viewModel { CompletionViewModel(store) }
                    CompletionScreen(
                        { animateUndo(completion::undo) },
                        completion::restart,
                        !state.writing && !state.writeFailed
                    )
                }
            }
        }
        composable(Destination.Playlists.name) {
            val model = viewModel { PlaylistsViewModel(store) }
            val state by model.state.collectAsStateWithLifecycle()
            val editor by model.editor.collectAsStateWithLifecycle()
            PlaylistsScreen(
                state,
                editor,
                model::edit,
                model::change,
                model::save,
                model::refresh
            )
        }
        composable(Destination.Settings.name) {
            val model = viewModel { SettingsViewModel(store) }
            val state by model.state.collectAsStateWithLifecycle()
            val failed by model.failed.collectAsStateWithLifecycle()
            SettingsScreen(state.canResetHistory, failed, model::reset)
        }
        composable(Destination.Gestures.name) { GestureSettings(store) }
    }
}
