package org.lumio.player.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.lumio.core.designsystem.component.navigation.LumioBottomNavigation
import org.lumio.core.designsystem.component.navigation.LumioNavDestination
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.navigation.Route
import org.lumio.feature.diagnostics.DiagnosticsRoute
import org.lumio.feature.favorites.FavoritesRoute
import org.lumio.feature.history.HistoryRoute
import org.lumio.feature.library.FolderScreen
import org.lumio.feature.library.HomeRoute
import org.lumio.feature.library.LibraryScreen
import org.lumio.feature.player.PlayerRoute
import org.lumio.feature.playlists.PlaylistsRoute
import org.lumio.feature.settings.SettingsRoute

private const val TRANSITION_DURATION_MS = 150

@Composable
fun LumioApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isPlayerScreen = currentRoute?.contains("Player") == true

    var currentDestination by remember { mutableStateOf(LumioNavDestination.HOME) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LumioTheme.colors.background,
        bottomBar = {
            if (!isPlayerScreen) {
                LumioBottomNavigation(
                    currentDestination = currentDestination,
                    onNavigateToDestination = { destination ->
                        currentDestination = destination
                        when (destination) {
                            LumioNavDestination.HOME -> navController.navigate(Route.Home) {
                                popUpTo(Route.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                            LumioNavDestination.LIBRARY -> navController.navigate(Route.Library()) {
                                popUpTo(Route.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                            LumioNavDestination.PLAYLISTS -> navController.navigate(Route.Playlist("")) {
                                popUpTo(Route.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                            LumioNavDestination.FAVORITES -> navController.navigate(Route.Favorites) {
                                popUpTo(Route.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                            LumioNavDestination.SETTINGS -> navController.navigate(Route.Settings) {
                                popUpTo(Route.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Home,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(TRANSITION_DURATION_MS)) },
            exitTransition = { fadeOut(animationSpec = tween(TRANSITION_DURATION_MS)) },
            popEnterTransition = { fadeIn(animationSpec = tween(TRANSITION_DURATION_MS)) },
            popExitTransition = { fadeOut(animationSpec = tween(TRANSITION_DURATION_MS)) },
        ) {
            composable<Route.Home> {
                HomeRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onMediaDetailsClick = { item -> navController.navigate(Route.Diagnostics(item.id)) },
                )
            }

            composable<Route.Library> {
                val route = it.toRoute<Route.Library>()
                LibraryScreen(
                    items = emptyList(),
                    folders = emptyList(),
                    initialCategory = route.category ?: "All",
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                )
            }

            composable<Route.Folder> {
                val route = it.toRoute<Route.Folder>()
                FolderScreen(
                    folderTitle = route.title,
                    items = emptyList(),
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Player> {
                val route = it.toRoute<Route.Player>()
                PlayerRoute(
                    mediaItemId = route.mediaItemId,
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Playlist> {
                PlaylistsRoute(
                    onPlaylistClick = {},
                )
            }

            composable<Route.Favorites> {
                FavoritesRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id)) },
                )
            }

            composable<Route.History> {
                HistoryRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id)) },
                )
            }

            composable<Route.Settings> {
                SettingsRoute()
            }

            composable<Route.Diagnostics> {
                val route = it.toRoute<Route.Diagnostics>()
                DiagnosticsRoute(
                    mediaItemId = route.mediaItemId,
                    onBackClick = { navController.popBackStack() },
                )
            }
        }
    }
}
