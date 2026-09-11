package org.lumio.player.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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

import org.lumio.core.designsystem.theme.LumioMotion

private fun getDestinationIndex(route: String?): Int = when {
    route == null -> -1
    route.contains("Home") -> 0
    route.contains("Library") -> 1
    route.contains("Folders") -> 2
    route.contains("Search") -> 3
    route.contains("Favorites") -> 4
    route.contains("Settings") -> 5
    else -> -1
}

private fun peerEnterTransition(
    initialRoute: String?,
    targetRoute: String?,
    motion: LumioMotion,
): EnterTransition {
    if (initialRoute?.contains("Player") == true) {
        return fadeIn(animationSpec = tween(motion.durationScreenExit))
    }
    val fromIdx = getDestinationIndex(initialRoute)
    val toIdx = getDestinationIndex(targetRoute)
    val movingRight = if (fromIdx != -1 && toIdx != -1) {
        toIdx >= fromIdx
    } else {
        false
    }
    val offsetMultiplier = if (movingRight) 1 else -1
    return slideInHorizontally(
        initialOffsetX = { (it / 4) * offsetMultiplier },
        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
    ) + fadeIn(animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate))
}

private fun peerExitTransition(
    initialRoute: String?,
    targetRoute: String?,
    motion: LumioMotion,
): ExitTransition {
    if (targetRoute?.contains("Player") == true) {
        return scaleOut(targetScale = 0.96f, animationSpec = tween(motion.durationScreenEnter, easing = motion.curveDecelerate)) +
            fadeOut(animationSpec = tween(motion.durationScreenEnter))
    }
    val fromIdx = getDestinationIndex(initialRoute)
    val toIdx = getDestinationIndex(targetRoute)
    val movingRight = if (fromIdx != -1 && toIdx != -1) {
        toIdx >= fromIdx
    } else {
        true
    }
    val offsetMultiplier = if (movingRight) -1 else 1
    return slideOutHorizontally(
        targetOffsetX = { (it / 4) * offsetMultiplier },
        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
    ) + fadeOut(animationSpec = tween(motion.durationNormal))
}

@Composable
fun LumioApp(
    modifier: Modifier = Modifier,
    initialMediaUri: String? = null,
    navController: NavHostController = rememberNavController(),
    viewModel: MainViewModel = hiltViewModel(),
) {
    val motion = LumioTheme.motion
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
                    animationSpec = tween(motion.durationScreenExit, easing = motion.curveDecelerate),
                ) + fadeIn(animationSpec = tween(motion.durationNormal)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(motion.durationScreenEnter, easing = motion.curveAccelerate),
                ) + fadeOut(animationSpec = tween(motion.durationNormal)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = tween(motion.durationNormal)),
                ) {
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
            enterTransition = { fadeIn(animationSpec = tween(motion.durationNormal)) },
            exitTransition = { fadeOut(animationSpec = tween(motion.durationNormal)) },
            popEnterTransition = { fadeIn(animationSpec = tween(motion.durationNormal)) },
            popExitTransition = { fadeOut(animationSpec = tween(motion.durationNormal)) },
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
                enterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                exitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
                popEnterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                popExitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
            ) {
                HomeRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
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
                enterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                exitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
                popEnterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                popExitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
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
                        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationSlow))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { -it / 4 },
                        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationSlow))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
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
                enterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                exitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
                popEnterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                popExitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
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
                        animationSpec = tween(motion.durationScreenEnter, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationNormal))
                },
                exitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(motion.durationScreenExit, easing = motion.curveStandard),
                    )
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(motion.durationNormal))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(motion.durationScreenExit, easing = motion.curveStandard),
                    )
                },
            ) {
                val route = it.toRoute<Route.Player>()
                PlayerRoute(
                    mediaItemId = route.mediaItemId,
                    initialIsAudio = route.isAudio,
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Playlist>(
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { it / 4 },
                        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationSlow))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { -it / 4 },
                        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationSlow))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
            ) {
                PlaylistsRoute(
                    onPlaylistClick = { _ -> },
                )
            }

            composable<Route.Favorites>(
                enterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                exitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
                popEnterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                popExitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
            ) {
                FavoritesRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                )
            }

            composable<Route.History>(
                enterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(motion.durationScreenExit))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 4 },
                            animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                        ) + fadeIn(animationSpec = tween(motion.durationSlow))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route?.contains("Player") == true) {
                        fadeOut(animationSpec = tween(motion.durationNormal))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                            ) + fadeOut(animationSpec = tween(motion.durationNormal))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.contains("Player") == true) {
                        fadeIn(animationSpec = tween(motion.durationScreenExit))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                        ) + fadeIn(animationSpec = tween(motion.durationSlow))
                    }
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
            ) {
                HistoryRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Settings>(
                enterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                exitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
                popEnterTransition = { peerEnterTransition(initialState.destination.route, targetState.destination.route, motion) },
                popExitTransition = { peerExitTransition(initialState.destination.route, targetState.destination.route, motion) },
            ) {
                SettingsRoute()
            }

            composable<Route.Search>(
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { -it / 8 },
                        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationNormal))
                },
                exitTransition = {
                    slideOutVertically(
                        targetOffsetY = { -it / 8 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(motion.durationNormal))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { -it / 8 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
            ) {
                val route = it.toRoute<Route.Search>()
                SearchRoute(
                    initialQuery = route.initialQuery,
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Diagnostics>(
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { it / 4 },
                        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationSlow))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { -it / 4 },
                        animationSpec = tween(motion.durationSlow, easing = motion.curveDecelerate),
                    ) + fadeIn(animationSpec = tween(motion.durationSlow))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = tween(motion.durationNormal, easing = motion.curveAccelerate),
                    ) + fadeOut(animationSpec = tween(motion.durationNormal))
                },
            ) {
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
