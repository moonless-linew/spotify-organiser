package ru.linew.spotify.organiser.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.savedstate.read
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
import ru.linew.spotify.organiser.reviewcore.presentation.CancelSelection
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewStore
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.back
import ru.linew.spotify.organiser.strings.gestures
import ru.linew.spotify.organiser.strings.liked
import ru.linew.spotify.organiser.strings.menu
import ru.linew.spotify.organiser.strings.playlists
import ru.linew.spotify.organiser.strings.review
import ru.linew.spotify.organiser.strings.text
import ru.linew.spotify.organiser.ui.icons.AppLogo
import ru.linew.spotify.organiser.ui.icons.DrawerGlyph
import ru.linew.spotify.organiser.ui.icons.DrawerIcon
import ru.linew.spotify.organiser.ui.icons.GestureArrow
import ru.linew.spotify.organiser.ui.icons.MenuIcon
import ru.linew.spotify.organiser.ui.theme.ReviewTheme

private enum class Destination(val title: org.jetbrains.compose.resources.StringResource, val icon: DrawerIcon) {
    Review(
        Res.string.review,
        DrawerIcon.Review
    ), Gestures(Res.string.gestures, DrawerIcon.Gestures), Playlists(Res.string.playlists, DrawerIcon.Playlists)
}

@Composable
fun ReviewHome(store: ReviewStore) {
    ReviewTheme { ReviewNavigation(store) }
}

@Composable
private fun ReviewNavigation(store: ReviewStore) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val current = Destination.entries.firstOrNull { it.name == route }
        ?: if (route == null) Destination.Review else Destination.Gestures
    val editing = entry?.arguments?.read { getStringOrNull("direction") }?.let(Direction::valueOf)
    val heading = when {
        editing != null -> editing.title
        current == Destination.Review -> Res.string.liked
        else -> current.title
    }
    val menuLabel = (if (editing != null) Res.string.back else Res.string.menu).text()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    fun navigate(destination: Destination) {
        nav.navigate(destination.name) {
            popUpTo(Destination.Review.name)
            launchSingleTop = true
        }
    }
    ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = drawer.isOpen && editing == null, drawerContent = {
        ModalDrawerSheet(Modifier.widthIn(max = 320.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Spotify Organiser", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                AppLogo()
            }
            Destination.entries.forEach { destination ->
                NavigationDrawerItem(
                    label = { Text(destination.title.text()) },
                    selected = current == destination,
                    icon = {
                        DrawerGlyph(destination.icon, drawer.currentValue == DrawerValue.Open)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                    onClick = {
                        scope.launch {
                            drawer.close()
                            navigate(destination)
                        }
                    }
                )
            }
        }
    }) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton({
                        if (editing != null) {
                            nav.popBackStack()
                        } else {
                            store.dispatch(CancelSelection)
                            scope.launch { drawer.open() }
                        }
                    }, modifier = Modifier.semantics { contentDescription = menuLabel }) {
                        if (editing != null) GestureArrow(270f) else MenuIcon()
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        heading.text(),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider()
                ReviewDestinations(store, nav)
            }
        }
    }
}

@Composable
private fun GesturePanels(
    store: ReviewStore,
    wide: Boolean,
    direction: Direction?,
    edit: (Direction) -> Unit,
    back: () -> Unit
) {
    val selected = direction ?: Direction.North
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        if (wide || direction == null) {
            Box(if (wide) Modifier.weight(1f) else Modifier.widthIn(max = 650.dp).fillMaxWidth()) {
                val model = viewModel { GesturesViewModel(store) }
                val settings by model.settings.collectAsStateWithLifecycle()
                GesturesScreen(settings, edit, model::toggle)
            }
        }
        if (wide || direction != null) {
            Box(if (wide) Modifier.weight(1f) else Modifier.widthIn(max = 650.dp).fillMaxWidth()) {
                val model = viewModel(key = selected.name) { AssignmentViewModel(selected, store) }
                val state by model.state.collectAsStateWithLifecycle()
                AssignmentScreen(selected, state, model::retry) {
                    model.assign(it)
                    if (!wide) back()
                }
            }
        }
    }
}

@Composable
private fun ReviewDestinations(store: ReviewStore, nav: androidx.navigation.NavHostController) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 840.dp && maxWidth > maxHeight
        NavHost(nav, startDestination = Destination.Review.name, modifier = Modifier.fillMaxSize()) {
            composable(Destination.Review.name) {
                val model = viewModel { ReviewViewModel(store) }
                val state by model.state.collectAsStateWithLifecycle()
                ReviewScreen(state, model::dispatch) { animateUndo ->
                    val completion = viewModel { CompletionViewModel(store) }
                    CompletionScreen({ animateUndo(completion::undo) }, completion::restart)
                }
            }
            composable(Destination.Playlists.name) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 650.dp).fillMaxWidth()) {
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
                }
            }
            fun openEditor(direction: Direction) {
                nav.navigate("assignment/${direction.name}") {
                    popUpTo(Destination.Gestures.name)
                    launchSingleTop = true
                }
            }
            composable(Destination.Gestures.name) {
                GesturePanels(store, wide, null, ::openEditor) {}
            }
            composable("assignment/{direction}") { item ->
                val direction = Direction.valueOf(
                    item.arguments?.read { getString("direction") } ?: Direction.North.name
                )
                GesturePanels(store, wide, direction, ::openEditor) { nav.popBackStack() }
            }
        }
    }
}
