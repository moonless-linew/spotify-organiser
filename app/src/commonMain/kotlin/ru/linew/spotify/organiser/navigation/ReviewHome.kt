package ru.linew.spotify.organiser.navigation

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import ru.linew.spotify.organiser.assignment.ui.AssignmentRoute
import ru.linew.spotify.organiser.completion.ui.CompletionRoute
import ru.linew.spotify.organiser.gestures.ui.GesturesRoute
import ru.linew.spotify.organiser.playlists.ui.PlaylistsRoute
import ru.linew.spotify.organiser.review.ui.ReviewRoute
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.CancelSelection
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewSessionStore
import ru.linew.spotify.organiser.settings.ui.SettingsRoute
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
    Review(Res.string.review, DrawerIcon.Review),
    Gestures(Res.string.gestures, DrawerIcon.Gestures),
    Playlists(Res.string.playlists, DrawerIcon.Playlists),
    Settings(Res.string.settings, DrawerIcon.Settings)
}

@Composable
fun ReviewHome(store: ReviewSessionStore, player: TrackPlayer? = null, signOut: (suspend () -> Boolean)? = null) {
    ReviewTheme { ReviewNavigation(store, player, signOut) }
}

@Composable
private fun ReviewNavigation(store: ReviewSessionStore, player: TrackPlayer?, signOut: (suspend () -> Boolean)?) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val current = Destination.entries.firstOrNull { it.name == route }
        ?: Destination.Review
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
                ReviewHeader(current) {
                    scope.launch {
                        store.dispatch(CancelSelection)
                        drawer.open()
                    }
                }
                ReviewDestinations(store, player, nav)
            }
        }
    }
}

@Composable
private fun ReviewHeader(current: Destination, openMenu: () -> Unit) {
    val menuLabel = Res.string.menu.text()

    Row(
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .fillMaxWidth().height(58.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(openMenu, modifier = Modifier.semantics { contentDescription = menuLabel }) {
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

    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().safeHorizontalPadding().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(DrawerLinks.TITLE, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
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
        DrawerItem(DrawerLinks.GITHUB, DrawerIcon.ExternalLink, open) {
            uriHandler.openUri(DrawerLinks.REPOSITORY)
            close()
        }

        if (signOut != null) SignOutItem(open, signOut)
    }
}

@Composable
private fun SignOutItem(open: Boolean, signOut: suspend () -> Boolean) {
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var signOutFailed by remember { mutableStateOf(false) }

    DrawerItem(Res.string.sign_out.text(), DrawerIcon.SignOut, open) {
        if (signingOut) return@DrawerItem

        signingOut = true
        scope.launch {
            try {
                signOutFailed = !signOut()
            } finally {
                signingOut = false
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
private fun ReviewDestinations(store: ReviewSessionStore, player: TrackPlayer?, nav: NavHostController) {
    NavHost(nav, startDestination = Destination.Review.name, modifier = Modifier.fillMaxSize()) {
        composable(Destination.Review.name) { ReviewRoute.Content(store, player, CompletionRoute) }
        composable(Destination.Playlists.name) { PlaylistsRoute.Content(store) }
        composable(Destination.Settings.name) { SettingsRoute.Content(store) }
        composable(Destination.Gestures.name) { GesturesRoute.Content(store, AssignmentRoute) }
    }
}

private object DrawerLinks {
    const val TITLE = "Spotify Organiser"
    const val GITHUB = "GitHub"
    const val REPOSITORY = "https://github.com/moonless-linew/spotify-organiser"
}
