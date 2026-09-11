package org.lumio.player.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.component.logo.LumioLogo
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.lumio.core.designsystem.component.navigation.LumioBottomNavigation
import org.lumio.core.designsystem.component.navigation.LumioNavDestination
import org.lumio.core.designsystem.component.player.LumioMiniPlayer
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.navigation.Route
import org.lumio.feature.diagnostics.DiagnosticsRoute
import org.lumio.feature.favorites.FavoritesRoute
import org.lumio.feature.history.HistoryRoute
import org.lumio.feature.library.FolderRoute
import org.lumio.feature.library.FoldersRoute
import org.lumio.feature.library.HomeRoute
import org.lumio.feature.library.LibraryRoute
import org.lumio.feature.library.OnboardingScreen
import org.lumio.feature.library.SearchRoute
import org.lumio.feature.player.PlayerRoute
import org.lumio.feature.player.component.QueueSheet
import org.lumio.feature.playlists.PlaylistsRoute
import org.lumio.feature.settings.SettingsRoute
import org.lumio.player.MainViewModel

private const val TRANSITION_DURATION_MS = 150

@Composable
fun LumioApp(
    modifier: Modifier = Modifier,
    initialMediaUri: String? = null,
    navController: NavHostController = rememberNavController(),
    viewModel: MainViewModel = hiltViewModel(),
) {
    val isOnboardingCompleted by viewModel.isOnboardingCompleted.collectAsStateWithLifecycle()
    var showMiniPlayerQueue by remember { mutableStateOf(false) }

    if (isOnboardingCompleted == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(LumioTheme.colors.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                LumioLogo(size = 96.dp)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Lumio",
                    style = LumioTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = LumioTheme.colors.onSurface,
                )
            }
        }
        return
    }

    val startDestination: Route = if (isOnboardingCompleted == false && initialMediaUri.isNullOrBlank()) {
        Route.Onboarding
    } else {
        Route.Home
    }

    LaunchedEffect(initialMediaUri) {
        if (!initialMediaUri.isNullOrBlank()) {
            navController.navigate(Route.Player(initialMediaUri))
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isOnboardingScreen = currentRoute?.contains("Onboarding") == true
    val isPlayerScreen = currentRoute?.contains("Player") == true

    val currentMedia by viewModel.currentMedia.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val position by viewModel.position.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()

    val currentDestination = when {
        currentRoute?.contains("Search") == true -> LumioNavDestination.SEARCH
        currentRoute?.contains("Folders") == true -> LumioNavDestination.FOLDERS
        currentRoute?.contains("Library") == true || currentRoute?.contains("Folder") == true -> LumioNavDestination.LIBRARY
        currentRoute?.contains("Favorites") == true -> LumioNavDestination.FAVORITES
        currentRoute?.contains("Settings") == true -> LumioNavDestination.SETTINGS
        else -> LumioNavDestination.HOME
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LumioTheme.colors.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = !isPlayerScreen && !isOnboardingScreen,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                ) + fadeIn(animationSpec = tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                ) + fadeOut(animationSpec = tween(160)),
            ) {
                Column {
                    LumioMiniPlayer(
                        mediaItem = currentMedia,
                        isPlaying = isPlaying,
                        position = position,
                        duration = duration,
                        onPlayPauseClick = viewModel::togglePlayPause,
                        onNextClick = viewModel::playNext,
                        onDismissClick = viewModel::dismissMedia,
                        onQueueClick = { showMiniPlayerQueue = true },
                        onClick = {
                            currentMedia?.id?.let { id ->
                                navController.navigate(Route.Player(id, currentMedia?.isAudio))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    LumioBottomNavigation(
                        currentDestination = currentDestination,
                        onNavigateToDestination = { destination ->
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
                                LumioNavDestination.FOLDERS -> navController.navigate(Route.Folders) {
                                    popUpTo(Route.Home) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                LumioNavDestination.SEARCH -> navController.navigate(Route.Search()) {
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
            }
        },
    ) { _ ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(animationSpec = tween(TRANSITION_DURATION_MS)) },
            exitTransition = { fadeOut(animationSpec = tween(TRANSITION_DURATION_MS)) },
            popEnterTransition = { fadeIn(animationSpec = tween(TRANSITION_DURATION_MS)) },
            popExitTransition = { fadeOut(animationSpec = tween(TRANSITION_DURATION_MS)) },
        ) {
            composable<Route.Onboarding> {
                OnboardingScreen(
                    onCompleteOnboarding = {
                        viewModel.completeOnboarding()
                        navController.navigate(Route.Home) {
                            popUpTo(Route.Onboarding) { inclusive = true }
                        }
                    },
                )
            }

            composable<Route.Home>(
                enterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route?.contains("Player") == true) {
                        fadeOut(animationSpec = tween(240))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
            ) {
                HomeRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio, fromHome = true)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onMediaDetailsClick = { item -> navController.navigate(Route.Diagnostics(item.id)) },
                    onSearchClick = { navController.navigate(Route.Search()) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onHistoryClick = { navController.navigate(Route.History) },
                    onCategoryClick = { category -> navController.navigate(Route.Library(category)) },
                    onPlaylistsClick = { navController.navigate(Route.Playlist("")) },
                    onFavoritesClick = { navController.navigate(Route.Favorites) },
                )
            }

            composable<Route.Library>(
                enterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route?.contains("Player") == true) {
                        fadeOut(animationSpec = tween(240))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
            ) {
                val route = it.toRoute<Route.Library>()
                LibraryRoute(
                    initialCategory = route.category ?: "All",
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                )
            }

            composable<Route.Folder>(
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { -it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
            ) {
                val route = it.toRoute<Route.Folder>()
                FolderRoute(
                    folderId = route.folderId,
                    folderTitle = route.title,
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Folders>(
                enterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route?.contains("Player") == true) {
                        fadeOut(animationSpec = tween(240))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
            ) {
                FoldersRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Player>(
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                    ) + fadeIn(animationSpec = tween(240))
                },
                exitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(200))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(240))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(200))
                },
            ) {
                val route = it.toRoute<Route.Player>()
                PlayerRoute(
                    mediaItemId = route.mediaItemId,
                    initialIsAudio = route.isAudio,
                    fromHome = route.fromHome,
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Playlist> {
                PlaylistsRoute(
                    onPlaylistClick = { _ -> },
                )
            }

            composable<Route.Favorites>(
                enterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route?.contains("Player") == true) {
                        fadeOut(animationSpec = tween(240))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
            ) {
                FavoritesRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                )
            }

            composable<Route.History>(
                enterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route?.contains("Player") == true) {
                        fadeOut(animationSpec = tween(240))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
            ) {
                HistoryRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Settings>(
                enterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route?.contains("Player") == true) {
                        fadeOut(animationSpec = tween(240))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(240))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(TRANSITION_DURATION_MS))
                    }
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(TRANSITION_DURATION_MS))
                },
            ) {
                SettingsRoute()
            }

            composable<Route.Search>(
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { -it / 10 },
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                    ) + fadeIn(animationSpec = tween(180))
                },
                exitTransition = {
                    slideOutVertically(
                        targetOffsetY = { -it / 10 },
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(160))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(180))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { -it / 10 },
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(160))
                },
            ) {
                val route = it.toRoute<Route.Search>()
                SearchRoute(
                    initialQuery = route.initialQuery,
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Diagnostics> {
                val route = it.toRoute<Route.Diagnostics>()
                DiagnosticsRoute(
                    mediaItemId = route.mediaItemId,
                    onBackClick = { navController.popBackStack() },
                )
            }
        }

        if (showMiniPlayerQueue) {
            val queue by viewModel.queue.collectAsStateWithLifecycle()
            val currentIndex by viewModel.currentIndex.collectAsStateWithLifecycle()
            QueueSheet(
                queue = queue,
                currentIndex = currentIndex,
                onTrackSelect = { index ->
                    viewModel.playQueueIndex(index)
                },
                onDismiss = { showMiniPlayerQueue = false },
            )
        }
    }
}
