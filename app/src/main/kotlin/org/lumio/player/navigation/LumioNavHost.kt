package org.lumio.player.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.navigation.NavGraph.Companion.findStartDestination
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
import org.lumio.feature.library.MusicRoute
import org.lumio.feature.library.OnboardingScreen
import org.lumio.feature.library.SearchRoute
import org.lumio.feature.library.VideosRoute
import org.lumio.core.model.media.MediaItem
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.component.MediaInfoSheet
import org.lumio.feature.player.PlayerRoute
import org.lumio.feature.player.component.QueueSheet
import org.lumio.feature.playlists.PlaylistsRoute
import org.lumio.feature.settings.SettingsRoute
import org.lumio.player.MainViewModel

private const val TRANSITION_DURATION_MS = 220

private fun m3FadeThroughEnter(initialRoute: String?): EnterTransition {
    val fromPlayer = initialRoute?.contains("Player") == true
    return if (fromPlayer) {
        fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
    } else {
        fadeIn(animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) +
            scaleIn(initialScale = 0.96f, animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing))
    }
}

private fun m3FadeThroughExit(targetRoute: String?): ExitTransition {
    val toPlayer = targetRoute?.contains("Player") == true
    return if (toPlayer) {
        fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
    } else {
        fadeOut(animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.02f, animationSpec = tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing))
    }
}

private fun childScreenEnter(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { (it * 0.16f).toInt() },
        animationSpec = tween(260, easing = FastOutSlowInEasing),
    ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))

private fun childScreenExit(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { -(it * 0.10f).toInt() },
        animationSpec = tween(220, easing = FastOutSlowInEasing),
    ) + fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))

private fun childScreenPopEnter(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { -(it * 0.10f).toInt() },
        animationSpec = tween(240, easing = FastOutSlowInEasing),
    ) + fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))

private fun childScreenPopExit(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { (it * 0.16f).toInt() },
        animationSpec = tween(240, easing = FastOutSlowInEasing),
    ) + fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))


@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LumioApp(
    modifier: Modifier = Modifier,
    initialMediaUri: String? = null,
    onResetInitialMediaUri: () -> Unit = {},
    onPlayerActiveChanged: (Boolean) -> Unit = {},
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
            onResetInitialMediaUri()
        }
    }
    // Collect the full backstack so we can walk it to find the nearest tab screen
    val navBackStack by navController.currentBackStack.collectAsStateWithLifecycle()
    val currentRoute = navBackStack.lastOrNull()?.destination?.route

    val isOnboardingScreen = currentRoute?.contains("Onboarding") == true
    val isPlayerScreen = currentRoute?.contains("Player") == true

    LaunchedEffect(isPlayerScreen) {
        onPlayerActiveChanged(isPlayerScreen)
    }

    var selectedDetailsMediaItem by remember { mutableStateOf<MediaItem?>(null) }
    var isSelectionModeActive by remember { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        isSelectionModeActive = false
    }

    val currentMedia by viewModel.currentMedia.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    // Walk the backstack from the TOP to find the nearest *tab-level* screen.
    // This means sub-screens like Settings, History, Diagnostics etc. inherit the
    // highlighted tab of the screen that launched them, instead of deselecting all tabs.
    val currentDestination = navBackStack.lastOrNull { entry ->
        val r = entry.destination.route ?: return@lastOrNull false
        r.contains("Home") ||
            r.contains("Videos") ||
            r.contains("Music") ||
            r.contains("Folder") || // covers Route.Folders AND Route.Folder (detail)
            r.contains("Favorites") ||
            r.contains("Search")
    }?.destination?.route?.let { r ->
        when {
            r.contains("Videos") -> LumioNavDestination.VIDEOS
            r.contains("Music") -> LumioNavDestination.MUSIC
            r.contains("Folder") -> LumioNavDestination.FOLDERS
            r.contains("Favorites") -> LumioNavDestination.FAVORITES
            r.contains("Search") -> LumioNavDestination.SEARCH
            else -> LumioNavDestination.HOME
        }
    } ?: LumioNavDestination.HOME

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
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
                enterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                exitTransition = { m3FadeThroughExit(targetState.destination.route) },
                popEnterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                popExitTransition = { m3FadeThroughExit(targetState.destination.route) },
            ) {
                HomeRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio, suppressResumePrompt = true)) },
                    onStartOverClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio, startOver = true)) },
                    onPlayAsAudio = { item -> navController.navigate(Route.Player(item.id, isAudio = true)) },
                    onVaultClick = { navController.navigate(Route.Vault) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onSearchClick = { navController.navigate(Route.Search()) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onHistoryClick = { navController.navigate(Route.History) },
                    onCategoryClick = { category ->
                        when (category) {
                            "Videos" -> navController.navigate(Route.Videos)
                            "Audio" -> navController.navigate(Route.Music)
                            "Files" -> navController.navigate(Route.Folders)
                            else -> navController.navigate(Route.Library(category))
                        }
                    },
                    onPlaylistsClick = { navController.navigate(Route.Playlists) },
                    onFavoritesClick = { navController.navigate(Route.Favorites) },
                )
            }

            composable<Route.Videos>(
                enterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                exitTransition = { m3FadeThroughExit(targetState.destination.route) },
                popEnterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                popExitTransition = { m3FadeThroughExit(targetState.destination.route) },
            ) {
                VideosRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, false)) },
                    onPlayAsAudio = { item -> navController.navigate(Route.Player(item.id, isAudio = true)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onSearchClick = { navController.navigate(Route.Search()) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                )
            }

            composable<Route.Music>(
                enterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                exitTransition = { m3FadeThroughExit(targetState.destination.route) },
                popEnterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                popExitTransition = { m3FadeThroughExit(targetState.destination.route) },
            ) {
                MusicRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, true)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onSearchClick = { navController.navigate(Route.Search(filter = "AUDIO")) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                )
            }

            composable<Route.Library>(
                enterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                exitTransition = { m3FadeThroughExit(targetState.destination.route) },
                popEnterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                popExitTransition = { m3FadeThroughExit(targetState.destination.route) },
            ) {
                val route = it.toRoute<Route.Library>()
                LibraryRoute(
                    initialCategory = route.category ?: "All",
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                )
            }

            composable<Route.Folder>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                val route = it.toRoute<Route.Folder>()
                FolderRoute(
                    folderId = route.folderId,
                    folderTitle = route.title,
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onPlayAsAudio = { item -> navController.navigate(Route.Player(item.id, isAudio = true)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Folders>(
                enterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                exitTransition = { m3FadeThroughExit(targetState.destination.route) },
                popEnterTransition = { m3FadeThroughEnter(initialState.destination.route) },
                popExitTransition = { m3FadeThroughExit(targetState.destination.route) },
            ) {
                FoldersRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                )
            }

            composable<Route.Player>(
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(340, easing = FastOutSlowInEasing),
                    ) + fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(180))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                    ) + fadeOut(animationSpec = tween(180))
                },
            ) {
                val route = it.toRoute<Route.Player>()
                PlayerRoute(
                    mediaItemId = route.mediaItemId,
                    initialIsAudio = route.isAudio,
                    isVault = route.isVault,
                    startOver = route.startOver,
                    suppressResumePrompt = route.suppressResumePrompt,
                    onBackClick = {
                        if (route.isAudio == true && navController.previousBackStackEntry?.destination?.route?.contains("Player") == true) {
                            navController.popBackStack<Route.Player>(inclusive = true)
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onSearchClick = {
                        val filter = if (route.isAudio == true) "AUDIO" else null
                        navController.navigate(Route.Search(filter = filter))
                    },
                )
            }

            composable<Route.Playlists>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                org.lumio.feature.playlists.PlaylistsRoute(
                    onPlaylistClick = { playlist -> navController.navigate(Route.Playlist(playlist.id)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Playlist>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                val route = it.toRoute<Route.Playlist>()
                if (route.playlistId.isNotBlank()) {
                    org.lumio.feature.playlists.PlaylistDetailRoute(
                        playlistId = route.playlistId,
                        onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                        onBackClick = { navController.popBackStack() },
                    )
                } else {
                    org.lumio.feature.playlists.PlaylistsRoute(
                        onPlaylistClick = { playlist -> navController.navigate(Route.Playlist(playlist.id)) },
                        onBackClick = { navController.popBackStack() },
                    )
                }
            }

            composable<Route.Favorites>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                FavoritesRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.History>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                HistoryRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(item.id, item.isAudio)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Settings>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                SettingsRoute(
                    onBackClick = { navController.popBackStack() },
                    onVaultClick = { navController.navigate(Route.Vault) },
                )
            }

            composable<Route.Vault>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                org.lumio.feature.library.VaultRoute(
                    onBackClick = { navController.popBackStack() },
                    onMediaClick = { item, isAudio ->
                        navController.navigate(Route.Player(item.id, isAudio = isAudio, isVault = true))
                    },
                )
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
                    onMediaClick = { item ->
                        val hasPlayerOnStack = navController.currentBackStack.value.any { entry ->
                            entry.destination.route?.contains("Player") == true
                        }
                        if (hasPlayerOnStack) {
                            navController.popBackStack<Route.Player>(inclusive = true)
                        } else {
                            navController.popBackStack()
                        }
                        navController.navigate(Route.Player(item.id, item.isAudio))
                    },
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

        val isChildRoute = currentRoute?.let { r ->
            (r.contains("Route.Folder") && !r.contains("Route.Folders")) ||
            (r.contains("Route.Playlist") && !r.contains("Route.Playlists")) ||
            r.contains("Route.Vault") ||
            r.contains("Route.Diagnostics") ||
            r.contains("Route.Player") ||
            r.contains("Route.Onboarding") ||
            r.contains("Route.Settings") ||
            r.contains("Route.History") ||
            r.contains("Route.Favorites") ||
            r.contains("Route.Playlists")
        } ?: false

        val isImeVisible = WindowInsets.isImeVisible
        val showBottomBar = !isChildRoute && !isImeVisible && !isSelectionModeActive
        val showMiniPlayer = !isPlayerScreen && !isOnboardingScreen && !isImeVisible && !isSelectionModeActive && currentMedia != null && currentMedia?.isAudio == true

        AnimatedVisibility(
            visible = showMiniPlayer || showBottomBar,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(280, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(220, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = if (!showBottomBar) {
                    Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp)
                } else Modifier,
            ) {
                if (showMiniPlayer) {
                    LumioMiniPlayer(
                        mediaItem = currentMedia,
                        isPlaying = isPlaying,
                        positionProvider = { viewModel.position.value },
                        durationProvider = { viewModel.duration.value },
                        onPlayPauseClick = viewModel::togglePlayPause,
                        onNextClick = viewModel::playNext,
                        onDismissClick = viewModel::dismissMedia,
                        onQueueClick = { showMiniPlayerQueue = true },
                        onSeek = viewModel::seekTo,
                        onClick = {
                            currentMedia?.id?.let { id ->
                                navController.navigate(Route.Player(id, currentMedia?.isAudio))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (showBottomBar) {
                    LumioBottomNavigation(
                        currentDestination = currentDestination,
                        onNavigateToDestination = { destination ->
                            // Always pop everything above Home (without removing Home itself),
                            // then navigate to the chosen tab root. This guarantees sub-screens
                            // like Settings/History/Diagnostics are always dismissed on tab tap.
                            val navOpts = androidx.navigation.navOptions {
                                popUpTo<Route.Home> { inclusive = false }
                                launchSingleTop = true
                            }
                            when (destination) {
                                LumioNavDestination.HOME -> navController.navigate(Route.Home, navOpts)
                                LumioNavDestination.VIDEOS -> navController.navigate(Route.Videos, navOpts)
                                LumioNavDestination.MUSIC -> navController.navigate(Route.Music, navOpts)
                                LumioNavDestination.FOLDERS -> navController.navigate(Route.Folders, navOpts)
                                LumioNavDestination.SEARCH -> navController.navigate(Route.Search(), navOpts)
                                LumioNavDestination.FAVORITES -> navController.navigate(Route.Favorites, navOpts)
                                LumioNavDestination.SETTINGS -> navController.navigate(Route.Settings, navOpts)
                                LumioNavDestination.LIBRARY -> navController.navigate(Route.Library(), navOpts)
                            }
                        },
                    )
                }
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

        selectedDetailsMediaItem?.let { item ->
            MediaInfoSheet(
                uiState = PlayerUiState(mediaItem = item),
                onDismiss = { selectedDetailsMediaItem = null },
            )
        }
    }
}
