package org.lumio.player.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.component.navigation.LumioBottomNavigation
import org.lumio.core.designsystem.component.navigation.LumioNavDestination
import org.lumio.core.designsystem.component.player.LumioMiniPlayer
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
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
import org.lumio.feature.player.PlayerRoute
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.component.MediaInfoSheet
import org.lumio.feature.player.component.QueueSheet
import org.lumio.feature.playlists.PlaylistDetailRoute
import org.lumio.feature.playlists.PlaylistsRoute
import org.lumio.feature.settings.SettingsRoute
import org.lumio.player.MainViewModel

private const val SCREEN_ENTER_DURATION_MS = 250
private const val SCREEN_EXIT_DURATION_MS = 220
private const val PLAYER_ENTER_DURATION_MS = 340
private const val PLAYER_EXIT_DURATION_MS = 300

private fun encodeMediaId(rawId: String): String =
    try {
        android.net.Uri.encode(rawId)
    } catch (_: Exception) {
        rawId
    }

private fun decodeMediaId(encodedId: String): String =
    try {
        android.net.Uri.decode(encodedId)
    } catch (_: Exception) {
        encodedId
    }

private fun childScreenEnter(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { it },
        animationSpec = tween(SCREEN_ENTER_DURATION_MS, easing = FastOutSlowInEasing),
    ) + fadeIn(animationSpec = tween(SCREEN_ENTER_DURATION_MS))

private fun childScreenExit(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { -(it * 0.25f).toInt() },
        animationSpec = tween(SCREEN_EXIT_DURATION_MS, easing = FastOutLinearInEasing),
    ) + fadeOut(animationSpec = tween(SCREEN_EXIT_DURATION_MS))

private fun childScreenPopEnter(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { -(it * 0.25f).toInt() },
        animationSpec = tween(SCREEN_ENTER_DURATION_MS, easing = FastOutSlowInEasing),
    ) + fadeIn(animationSpec = tween(SCREEN_ENTER_DURATION_MS))

private fun childScreenPopExit(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec = tween(SCREEN_EXIT_DURATION_MS, easing = FastOutSlowInEasing),
    ) + fadeOut(animationSpec = tween(SCREEN_EXIT_DURATION_MS))

private fun rootScreenExit(targetRoute: String?): ExitTransition {
    return if (targetRoute?.contains("Player") == true) {
        fadeOut(animationSpec = tween(PLAYER_ENTER_DURATION_MS))
    } else {
        childScreenExit()
    }
}

private fun rootScreenPopEnter(initialRoute: String?): EnterTransition {
    return if (initialRoute?.contains("Player") == true) {
        fadeIn(animationSpec = tween(PLAYER_EXIT_DURATION_MS, easing = FastOutSlowInEasing))
    } else {
        childScreenPopEnter()
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LumioApp(
    modifier: Modifier = Modifier,
    initialMediaUri: String? = null,
    initialMediaMimeType: String? = null,
    initialMediaIsAudio: Boolean? = null,
    isExternalLaunch: Boolean = false,
    onResetInitialMediaUri: () -> Unit = {},
    onFinishActivity: () -> Unit = {},
    onPlayerActiveChanged: (Boolean) -> Unit = {},
    navController: NavHostController = rememberNavController(),
    viewModel: MainViewModel = hiltViewModel(),
) {
    val isOnboardingCompleted by viewModel.isOnboardingCompleted.collectAsStateWithLifecycle()
    var showMiniPlayerQueue by remember { mutableStateOf(false) }

    val hasHandledExternal = remember { mutableStateOf(!initialMediaUri.isNullOrBlank() && isExternalLaunch) }
    if (!initialMediaUri.isNullOrBlank() && isExternalLaunch) {
        hasHandledExternal.value = true
    }

    if (isOnboardingCompleted == null && !isExternalLaunch && !hasHandledExternal.value) {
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

    val initialExternalId = remember {
        if (!initialMediaUri.isNullOrBlank() && isExternalLaunch) {
            encodeMediaId(initialMediaUri)
        } else null
    }

    val startDestination: Route = remember {
        if (initialExternalId != null) {
            Route.Player(
                mediaItemId = initialExternalId,
                isAudio = initialMediaIsAudio,
                isExternal = true,
            )
        } else if (isOnboardingCompleted == false) {
            Route.Onboarding
        } else {
            Route.Home
        }
    }

    LaunchedEffect(initialMediaUri, isExternalLaunch) {
        if (!initialMediaUri.isNullOrBlank() && isExternalLaunch) {
            val encoded = encodeMediaId(initialMediaUri)
            val currentRouteName = navController.currentBackStackEntry?.destination?.route
            if (currentRouteName?.contains("Player") != true || navController.previousBackStackEntry != null) {
                navController.navigate(
                    Route.Player(
                        mediaItemId = encoded,
                        isAudio = initialMediaIsAudio,
                        isExternal = true,
                    ),
                ) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        inclusive = true
                    }
                    launchSingleTop = true
                }
            }
            onResetInitialMediaUri()
        }
    }

    val navBackStack by navController.currentBackStack.collectAsStateWithLifecycle()
    val currentRoute = navBackStack.lastOrNull()?.destination?.route
    val isPlayerScreen = currentRoute?.contains("Player") == true

    LaunchedEffect(isPlayerScreen) {
        onPlayerActiveChanged(isPlayerScreen)
    }

    var selectedDetailsMediaItem by remember { mutableStateOf<MediaItem?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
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
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    viewModel = viewModel,
                    initialTab = 0,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onQueueClick = { showMiniPlayerQueue = true },
                    isPlayerActive = isPlayerScreen,
                )
            }

            composable<Route.Videos>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    viewModel = viewModel,
                    initialTab = 1,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onQueueClick = { showMiniPlayerQueue = true },
                    isPlayerActive = isPlayerScreen,
                )
            }

            composable<Route.Audio>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    viewModel = viewModel,
                    initialTab = 2,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onQueueClick = { showMiniPlayerQueue = true },
                    isPlayerActive = isPlayerScreen,
                )
            }

            composable<Route.Music>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    viewModel = viewModel,
                    initialTab = 2,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onQueueClick = { showMiniPlayerQueue = true },
                    isPlayerActive = isPlayerScreen,
                )
            }

            composable<Route.Folders>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    viewModel = viewModel,
                    initialTab = 3,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    onQueueClick = { showMiniPlayerQueue = true },
                    isPlayerActive = isPlayerScreen,
                )
            }

            composable<Route.Player>(
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(PLAYER_ENTER_DURATION_MS, easing = FastOutSlowInEasing),
                    )
                },
                exitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(PLAYER_EXIT_DURATION_MS, easing = FastOutSlowInEasing),
                    )
                },
                popEnterTransition = {
                    EnterTransition.None
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(PLAYER_EXIT_DURATION_MS, easing = FastOutSlowInEasing),
                    )
                },
            ) {
                val route = it.toRoute<Route.Player>()
                val decodedMediaId = decodeMediaId(route.mediaItemId)
                PlayerRoute(
                    mediaItemId = decodedMediaId,
                    initialIsAudio = route.isAudio,
                    startOver = route.startOver,
                    suppressResumePrompt = route.suppressResumePrompt,
                    onBackClick = {
                        if (route.isExternal) {
                            onFinishActivity()
                        } else if (route.isAudio == true && navController.previousBackStackEntry?.destination?.route?.contains("Player") == true) {
                            navController.popBackStack<Route.Player>(inclusive = true)
                        } else if (navController.previousBackStackEntry == null) {
                            onFinishActivity()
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
                PlaylistsRoute(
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
                    PlaylistDetailRoute(
                        playlistId = route.playlistId,
                        onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio)) },
                        onBackClick = { navController.popBackStack() },
                    )
                } else {
                    PlaylistsRoute(
                        onPlaylistClick = { playlist -> navController.navigate(Route.Playlist(playlist.id)) },
                        onBackClick = { navController.popBackStack() },
                    )
                }
            }

            composable<Route.Library>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                val route = it.toRoute<Route.Library>()
                LibraryRoute(
                    initialCategory = route.category ?: "All",
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio)) },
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
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio)) },
                    onPlayAsAudio = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), isAudio = true)) },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Favorites>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                FavoritesRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio)) },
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
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio)) },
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
                )
            }

            composable<Route.Search>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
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
                        navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio))
                    },
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Diagnostics>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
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

        selectedDetailsMediaItem?.let { item ->
            MediaInfoSheet(
                uiState = PlayerUiState(mediaItem = item),
                onDismiss = { selectedDetailsMediaItem = null },
            )
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MainTabsScreen(
    navController: NavHostController,
    viewModel: MainViewModel,
    initialTab: Int = 0,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onQueueClick: () -> Unit,
    isPlayerActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tabs = remember {
        listOf(
            LumioNavDestination.HOME,
            LumioNavDestination.VIDEOS,
            LumioNavDestination.AUDIO,
            LumioNavDestination.FOLDERS,
        )
    }
    val pagerState = rememberPagerState(initialPage = initialTab.coerceIn(0, tabs.lastIndex)) { tabs.size }
    val coroutineScope = rememberCoroutineScope()
    var isSelectionModeActive by remember { mutableStateOf(false) }

    // Intercept Back button when not on Home tab (page 0): return to Home tab!
    BackHandler(enabled = pagerState.currentPage != 0 && !isSelectionModeActive) {
        coroutineScope.launch {
            pagerState.scrollToPage(0)
        }
    }

    val currentMedia by viewModel.currentMedia.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    val isImeVisible = WindowInsets.isImeVisible
    val showBottomBar = !isImeVisible && !isSelectionModeActive
    val showMiniPlayer = !isImeVisible && !isSelectionModeActive && currentMedia != null && currentMedia?.isAudio == true && !isPlayerActive

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = 3,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                0 -> HomeRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio, suppressResumePrompt = true)) },
                    onStartOverClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio, startOver = true)) },
                    onPlayAsAudio = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), isAudio = true)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onMediaDetailsClick = onMediaDetailsClick,
                    onSearchClick = { navController.navigate(Route.Search()) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onHistoryClick = { navController.navigate(Route.History) },
                    onCategoryClick = { category ->
                        val targetIndex = when (category) {
                            "Videos" -> 1
                            "Audio" -> 2
                            "Files" -> 3
                            else -> -1
                        }
                        if (targetIndex >= 0) {
                            coroutineScope.launch { pagerState.scrollToPage(targetIndex) }
                        } else {
                            navController.navigate(Route.Library(category))
                        }
                    },
                    onPlaylistsClick = { navController.navigate(Route.Playlists) },
                    onFavoritesClick = { navController.navigate(Route.Favorites) },
                )
                1 -> VideosRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), false)) },
                    onPlayAsAudio = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), isAudio = true)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onSearchClick = { navController.navigate(Route.Search()) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onMediaDetailsClick = onMediaDetailsClick,
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                )
                2 -> MusicRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), true)) },
                    onFolderClick = { folder -> navController.navigate(Route.Folder(folder.id, folder.name)) },
                    onSearchClick = { navController.navigate(Route.Search(filter = "AUDIO")) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onMediaDetailsClick = onMediaDetailsClick,
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                )
                3 -> FoldersRoute(
                    onMediaClick = { item -> navController.navigate(Route.Player(encodeMediaId(item.id), item.isAudio)) },
                    onBackClick = {
                        coroutineScope.launch { pagerState.scrollToPage(0) }
                    },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                )
            }
        }

        if (showMiniPlayer || showBottomBar) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (!showBottomBar) {
                            Modifier
                                .navigationBarsPadding()
                                .padding(bottom = 8.dp)
                        } else Modifier
                    ),
            ) {
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(PLAYER_EXIT_DURATION_MS, easing = FastOutSlowInEasing),
                    ) + fadeIn(animationSpec = tween(PLAYER_EXIT_DURATION_MS)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(PLAYER_ENTER_DURATION_MS, easing = FastOutLinearInEasing),
                    ) + fadeOut(animationSpec = tween(PLAYER_ENTER_DURATION_MS)),
                ) {
                    LumioMiniPlayer(
                        mediaItem = currentMedia,
                        isPlaying = isPlaying,
                        positionProvider = { viewModel.position.value },
                        durationProvider = { viewModel.duration.value },
                        onPlayPauseClick = viewModel::togglePlayPause,
                        onNextClick = viewModel::playNext,
                        onDismissClick = viewModel::dismissMedia,
                        onQueueClick = onQueueClick,
                        onSeek = viewModel::seekTo,
                        onClick = {
                            currentMedia?.id?.let { id ->
                                navController.navigate(Route.Player(encodeMediaId(id), currentMedia?.isAudio))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (showBottomBar) {
                    val currentTab = tabs[pagerState.currentPage]
                    LumioBottomNavigation(
                        currentDestination = currentTab,
                        onNavigateToDestination = { destination ->
                            val targetIndex = tabs.indexOf(destination)
                            if (targetIndex >= 0) {
                                coroutineScope.launch {
                                    pagerState.scrollToPage(targetIndex)
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
