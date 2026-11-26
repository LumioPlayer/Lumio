package org.lumio.player.navigation

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import org.lumio.core.designsystem.component.navigation.LumioNavigationRail
import org.lumio.core.designsystem.component.player.LumioMiniPlayer
import org.lumio.core.designsystem.theme.LocalMiniPlayerPadding
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.navigation.Route
import org.lumio.feature.diagnostics.DiagnosticsRoute
import androidx.compose.ui.graphics.Color
import org.lumio.feature.favorites.FavoritesRoute
import org.lumio.feature.history.HistoryRoute
import org.lumio.feature.library.FolderRoute
import org.lumio.feature.library.FoldersRoute
import org.lumio.feature.library.AudioRoute
import org.lumio.feature.library.OnboardingScreen
import org.lumio.feature.library.ProfileRoute
import org.lumio.feature.library.SearchRoute
import org.lumio.feature.library.StreamsRoute
import org.lumio.feature.library.VideosRoute
import org.lumio.feature.player.PlayerRoute
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.PlayerViewModel
import org.lumio.feature.player.component.CastMiniController
import org.lumio.feature.player.component.CastRemoteSheet
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import org.lumio.feature.player.component.ExpandableAudioPlayerSheet
import org.lumio.feature.player.component.MediaInfoSheet
import org.lumio.feature.player.component.QueueSheet
import org.lumio.feature.player.component.rememberAudioPlayerSheetState
import org.lumio.feature.playlists.PlaylistDetailRoute
import org.lumio.feature.playlists.PlaylistsRoute
import org.lumio.feature.settings.SettingsRoute
import org.lumio.player.MainViewModel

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

private fun childScreenEnter(): EnterTransition = LumioMotion.screenEnter()

private fun childScreenExit(): ExitTransition = LumioMotion.screenExit()

private fun childScreenPopEnter(): EnterTransition = LumioMotion.screenPopEnter()

private fun childScreenPopExit(): ExitTransition = LumioMotion.screenPopExit()

private fun rootScreenExit(targetRoute: String?): ExitTransition {
    return if (targetRoute?.contains("Player") == true) {
        ExitTransition.None
    } else {
        LumioMotion.screenExit()
    }
}

private fun rootScreenPopEnter(initialRoute: String?): EnterTransition {
    return if (initialRoute?.contains("Player") == true) {
        EnterTransition.None
    } else {
        LumioMotion.screenPopEnter()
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
    playerViewModel: PlayerViewModel = hiltViewModel(),
) {
    val isOnboardingCompleted by viewModel.isOnboardingCompleted.collectAsStateWithLifecycle()
    val sheetState = rememberAudioPlayerSheetState()
    val coroutineScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    fun handleMedia(item: MediaItem, forceAudio: Boolean? = null, queueIds: List<String>? = null) {
        val isAudio = forceAudio ?: item.isAudio
        if (isAudio) {
            playerViewModel.loadMedia(
                item.id,
                callerMimeType = if (forceAudio == true) "audio/*" else null,
                queueIds = queueIds,
            )
        } else {
            sheetState.collapse(coroutineScope)
            org.lumio.player.PlayerActivity.start(context, item.id, queueIds = queueIds)
        }
    }

    val handleMediaClick: (MediaItem, Boolean?) -> Unit = { item, forceAudio ->
        handleMedia(item, forceAudio, null)
    }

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

    val startDestination: Route = remember {
        if (isOnboardingCompleted == false) {
            Route.Onboarding
        } else {
            Route.Folders
        }
    }

    LaunchedEffect(initialMediaUri, isExternalLaunch) {
        if (!initialMediaUri.isNullOrBlank() && isExternalLaunch) {
            if (initialMediaIsAudio == true) {
                playerViewModel.loadMedia(initialMediaUri, callerMimeType = initialMediaMimeType)
                sheetState.expand(coroutineScope)
            } else {
                org.lumio.player.PlayerActivity.start(
                    context = context,
                    mediaItemId = initialMediaUri,
                    mimeType = initialMediaMimeType,
                )
            }
            onResetInitialMediaUri()
        }
    }

    val navBackStack by navController.currentBackStack.collectAsStateWithLifecycle()
    val currentRoute = navBackStack.lastOrNull()?.destination?.route
    val isPlayerScreen = currentRoute?.let { route ->
        route.contains(".Player") || (route.contains("Player") && !route.contains("Playlist"))
    } ?: false
    // Derived so the shell (and the whole NavHost subtree) only re-composes when the sheet
    // actually crosses the expansion threshold — not on every frame of the sheet animation.
    val isAudioPlayerExpanded by remember {
        derivedStateOf { sheetState.progress.value > 0.5f }
    }

    val shouldSuppressMiniPlayer = isPlayerScreen ||
        currentRoute?.contains("Customize") == true ||
        currentRoute?.contains("Diagnostics") == true ||
        currentRoute?.contains("Onboarding") == true

    var isMainTabBottomBarVisible by remember { mutableStateOf(true) }

    val isMainTab = currentRoute == null ||
        currentRoute.contains("Home") ||
        currentRoute.contains("Videos") ||
        currentRoute.contains("Audio") ||
        currentRoute.contains("Folders") ||
        currentRoute.contains("Profile")

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600 || configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isImeVisible = WindowInsets.isImeVisible

    // Structural: does this screen dock the mini player onto a bottom navigation bar at all?
    val hasBottomBarSlot = isMainTab && isMainTabBottomBarVisible && !isWideScreen
    // Transient: is the bar on screen right now? Drives the docking offset, never the shape.
    val miniPlayerDocked = hasBottomBarSlot && !isImeVisible

    val isAudioActive by playerViewModel.isAudioActive.collectAsStateWithLifecycle()
    val isCastingMedia by playerViewModel.isCastingMedia.collectAsStateWithLifecycle()
    val miniPlayerListPadding = if ((isAudioActive || isCastingMedia) && !shouldSuppressMiniPlayer && !hasBottomBarSlot) 88.dp else 0.dp

    LaunchedEffect(isPlayerScreen, isAudioPlayerExpanded) {
        onPlayerActiveChanged(isPlayerScreen || isAudioPlayerExpanded)
    }

    var selectedDetailsMediaItem by remember { mutableStateOf<MediaItem?>(null) }
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val hasCustomBackdrop = !userPreferences.appearance.customBackgroundUri.isNullOrBlank() ||
        !userPreferences.appearance.backgroundGradientPreset.isNullOrBlank()
    val rootBgColor = if (hasCustomBackdrop) Color.Transparent else LumioTheme.colors.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(rootBgColor),
    ) {
        CompositionLocalProvider(LocalMiniPlayerPadding provides miniPlayerListPadding) {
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
                        navController.navigate(Route.Folders) {
                            popUpTo(Route.Onboarding) { inclusive = true }
                        }
                    },
                )
            }

            composable<Route.Folders>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    onMediaClick = handleMediaClick,
                    initialTab = 0,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    viewModel = viewModel,
                    onBottomBarVisibilityChanged = { visible -> isMainTabBottomBarVisible = visible },
                )
            }

            composable<Route.Videos>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    onMediaClick = handleMediaClick,
                    initialTab = 1,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    viewModel = viewModel,
                    onBottomBarVisibilityChanged = { visible -> isMainTabBottomBarVisible = visible },
                )
            }

            composable<Route.Audio>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    onMediaClick = handleMediaClick,
                    initialTab = 2,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    viewModel = viewModel,
                    onBottomBarVisibilityChanged = { visible -> isMainTabBottomBarVisible = visible },
                )
            }

            composable<Route.Profile>(
                exitTransition = { rootScreenExit(targetState.destination.route) },
                popEnterTransition = { rootScreenPopEnter(initialState.destination.route) },
            ) {
                MainTabsScreen(
                    navController = navController,
                    onMediaClick = handleMediaClick,
                    initialTab = 3,
                    onMediaDetailsClick = { item -> selectedDetailsMediaItem = item },
                    viewModel = viewModel,
                    onBottomBarVisibilityChanged = { visible -> isMainTabBottomBarVisible = visible },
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
                if (route.isAudio == true) {
                    LaunchedEffect(decodedMediaId) {
                        playerViewModel.loadMedia(decodedMediaId, startOver = route.startOver, suppressResumePrompt = route.suppressResumePrompt)
                        sheetState.expand(coroutineScope)
                        navController.popBackStack()
                    }
                } else {
                    PlayerRoute(
                        mediaItemId = decodedMediaId,
                        initialIsAudio = false,
                        startOver = route.startOver,
                        suppressResumePrompt = route.suppressResumePrompt,
                        viewModel = playerViewModel,
                        onAudioModeMinimized = {
                            sheetState.collapse(coroutineScope)
                            navController.popBackStack()
                        },
                        onBackClick = {
                            if (route.isExternal) {
                                onFinishActivity()
                            } else if (navController.previousBackStackEntry == null) {
                                onFinishActivity()
                            } else {
                                navController.popBackStack()
                            }
                        },
                        onSearchClick = {
                            navController.navigate(Route.Search(filter = null))
                        },
                    )
                }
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
                        onMediaClick = { item, queueIds -> handleMedia(item, null, queueIds) },
                        onBackClick = { navController.popBackStack() },
                    )
                } else {
                    PlaylistsRoute(
                        onPlaylistClick = { playlist -> navController.navigate(Route.Playlist(playlist.id)) },
                        onBackClick = { navController.popBackStack() },
                    )
                }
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
                    onMediaClick = { item, queueIds -> handleMedia(item, null, queueIds) },
                    onPlayAsAudio = { item, queueIds -> handleMedia(item, true, queueIds) },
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
                    onMediaClick = { item, queueIds -> handleMedia(item, null, queueIds) },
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
                    onMediaClick = { item, queueIds -> handleMedia(item, null, queueIds) },
                    onBackClick = { navController.popBackStack() },
                    onExploreMedia = {
                        navController.navigate(Route.Videos) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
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
                    onCustomizeClick = { navController.navigate(Route.Customize) },
                )
            }

            composable<Route.Customize>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                org.lumio.feature.library.CustomizeRoute(
                    onBackClick = { navController.popBackStack() },
                )
            }

            composable<Route.Streams>(
                enterTransition = { childScreenEnter() },
                exitTransition = { childScreenExit() },
                popEnterTransition = { childScreenPopEnter() },
                popExitTransition = { childScreenPopExit() },
            ) {
                StreamsRoute(
                    onBackClick = { navController.popBackStack() },
                    onPlayStream = { item -> handleMediaClick(item, null) },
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
                        handleMediaClick(item, null)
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
        }

        selectedDetailsMediaItem?.let { item ->
            MediaInfoSheet(
                uiState = PlayerUiState(mediaItem = item),
                onDismiss = { selectedDetailsMediaItem = null },
            )
        }

        ExpandableAudioPlayerSheet(
            sheetState = sheetState,
            viewModel = playerViewModel,
            hasBottomBar = miniPlayerDocked,
            useFloatingPill = false,
            isVisible = !shouldSuppressMiniPlayer && !isCastingMedia,
            bottomBarHeight = 49.dp,
            onSearchClick = {
                sheetState.collapse(coroutineScope)
                navController.navigate(Route.Search(filter = "AUDIO"))
            },
            onVideoModeRequested = { videoItem ->
                sheetState.collapse(coroutineScope)
                org.lumio.player.PlayerActivity.start(context, videoItem.id)
            },
        )

        CastOverlaySection(
            playerViewModel = playerViewModel,
            miniPlayerDocked = miniPlayerDocked,
            shouldSuppressMiniPlayer = shouldSuppressMiniPlayer,
        )
    }
}

@Composable
private fun CastOverlaySection(
    playerViewModel: PlayerViewModel,
    miniPlayerDocked: Boolean,
    shouldSuppressMiniPlayer: Boolean,
) {
    val playerUiState by playerViewModel.uiState.collectAsStateWithLifecycle()
    var showCastRemoteSheet by remember { mutableStateOf(false) }
    var previousIsCasting by remember { mutableStateOf(playerUiState.isCastingMedia) }
    val context = LocalContext.current
    val activity = remember(context) {
        context as? android.app.Activity ?: generateSequence(context) {
            (it as? android.content.ContextWrapper)?.baseContext
        }.filterIsInstance<android.app.Activity>().firstOrNull()
    }
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600 || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val railStartOffset = if (isWideScreen) 80.dp else 0.dp

    LaunchedEffect(playerUiState.isCastingMedia) {
        if (playerUiState.isCastingMedia && !previousIsCasting) {
            showCastRemoteSheet = true
        } else if (!playerUiState.isCastingMedia) {
            showCastRemoteSheet = false
        }
        previousIsCasting = playerUiState.isCastingMedia
    }

    if (playerUiState.isCastingMedia && !shouldSuppressMiniPlayer) {
        val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomOffset = if (miniPlayerDocked) 49.dp + navBarInset else navBarInset
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = railStartOffset),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = bottomOffset)
                    .widthIn(max = 680.dp),
            ) {
                CastMiniController(
                    uiState = playerUiState,
                    onAction = playerViewModel::handleAction,
                    onClick = { showCastRemoteSheet = true },
                )
            }
        }
    }

    if (showCastRemoteSheet && playerUiState.isCastingMedia) {
        DisposableEffect(Unit) {
            try {
                if (activity?.isInMultiWindowMode != true) {
                    activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            } catch (_: Throwable) {}
            onDispose {
                try {
                    activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                } catch (_: Throwable) {}
            }
        }
        CastRemoteSheet(
            uiState = playerUiState,
            onAction = playerViewModel::handleAction,
            onDismiss = { showCastRemoteSheet = false },
            onToggleOrientation = {
                try {
                    if (activity?.isInMultiWindowMode != true) {
                        val isLandscape = activity?.resources?.configuration?.orientation == Configuration.ORIENTATION_LANDSCAPE
                        activity?.requestedOrientation = if (isLandscape) {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        } else {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    }
                } catch (_: Throwable) {}
            },
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MainTabsScreen(
    navController: NavHostController,
    onMediaClick: (MediaItem, Boolean?) -> Unit,
    initialTab: Int = 0,
    onMediaDetailsClick: (MediaItem) -> Unit,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onBottomBarVisibilityChanged: (Boolean) -> Unit = {},
) {
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val hasCustomBackdrop = !userPreferences.appearance.customBackgroundUri.isNullOrBlank() ||
        !userPreferences.appearance.backgroundGradientPreset.isNullOrBlank()
    val rootBgColor = if (hasCustomBackdrop) Color.Transparent else LumioTheme.colors.background

    val tabs = remember {
        listOf(
            LumioNavDestination.FOLDERS,
            LumioNavDestination.VIDEOS,
            LumioNavDestination.AUDIO,
            LumioNavDestination.PROFILE,
        )
    }
    val pagerState = rememberPagerState(initialPage = initialTab.coerceIn(0, tabs.lastIndex)) { tabs.size }
    val coroutineScope = rememberCoroutineScope()
    var isSelectionModeActive by remember { mutableStateOf(false) }
    var previousPage by remember { mutableIntStateOf(pagerState.currentPage) }
    var isScrollBarsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(pagerState.currentPage) {
        isScrollBarsVisible = true
    }

    // Intercept Back button when not on Files tab (page 0): return to Files tab!
    BackHandler(enabled = pagerState.currentPage != 0 && !isSelectionModeActive) {
        previousPage = pagerState.currentPage
        coroutineScope.launch {
            pagerState.scrollToPage(0)
        }
    }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600 || configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isImeVisible = WindowInsets.isImeVisible

    val showBottomBar = isScrollBarsVisible && !isImeVisible && !isSelectionModeActive && !isWideScreen

    LaunchedEffect(showBottomBar) {
        onBottomBarVisibilityChanged(showBottomBar)
    }

    val pagerContent: @Composable () -> Unit = {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            // Keep only the visible tab composed. Pre-composing neighbours meant three whole
            // library screens (each a grid of thumbnails) ran their thumbnail pipelines at once,
            // tripling decode work and heap use during scroll.
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                0 -> FoldersRoute(
                    fromThreeIcons = previousPage in 1..2,
                    onMediaClick = { item -> onMediaClick(item, null) },
                    onBackClick = { },
                    onSearchClick = { query -> navController.navigate(Route.Search(initialQuery = query ?: "", filter = null)) },
                    onStreamClick = { navController.navigate(Route.Streams) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onMediaDetailsClick = onMediaDetailsClick,
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                    onScrollBarsVisibilityChanged = { visible -> isScrollBarsVisible = visible },
                    isActive = pagerState.currentPage == 0,
                )
                1 -> VideosRoute(
                    fromFolders = previousPage == 0,
                    onMediaClick = { item -> onMediaClick(item, false) },
                    onPlayAsAudio = { item -> onMediaClick(item, true) },
                    onSearchClick = { query -> navController.navigate(Route.Search(initialQuery = query ?: "", filter = null)) },
                    onStreamClick = { navController.navigate(Route.Streams) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onMediaDetailsClick = onMediaDetailsClick,
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                    onScrollBarsVisibilityChanged = { visible -> isScrollBarsVisible = visible },
                )
                2 -> AudioRoute(
                    fromFolders = previousPage == 0,
                    onMediaClick = { item -> onMediaClick(item, true) },
                    onSearchClick = { query -> navController.navigate(Route.Search(initialQuery = query ?: "", filter = "AUDIO")) },
                    onStreamClick = { navController.navigate(Route.Streams) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onMediaDetailsClick = onMediaDetailsClick,
                    onSelectionModeActiveChanged = { active -> isSelectionModeActive = active },
                    onScrollBarsVisibilityChanged = { visible -> isScrollBarsVisible = visible },
                )
                3 -> ProfileRoute(
                    onPlaylistsClick = { navController.navigate(Route.Playlists) },
                    onFavoritesClick = { navController.navigate(Route.Favorites) },
                    onHistoryClick = { navController.navigate(Route.History) },
                    onSettingsClick = { navController.navigate(Route.Settings) },
                    onCustomizeClick = { navController.navigate(Route.Customize) },
                    onStreamClick = { navController.navigate(Route.Streams) },
                    onPlayStream = { item -> onMediaClick(item, null) },
                )
            }
        }
    }

    if (isWideScreen) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(rootBgColor),
        ) {
            LumioNavigationRail(
                currentDestination = tabs[pagerState.currentPage],
                onNavigateToDestination = { destination ->
                    val targetIndex = tabs.indexOf(destination)
                    if (targetIndex >= 0) {
                        previousPage = pagerState.currentPage
                        coroutineScope.launch {
                            pagerState.scrollToPage(targetIndex)
                        }
                    }
                },
                profileAvatarId = userPreferences.profile.avatarId,
                profileCustomAvatarUri = userPreferences.profile.customAvatarUri,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                pagerContent()
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(rootBgColor),
        ) {
            pagerContent()

            val density = LocalDensity.current
            val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomBarHeightPx = with(density) { (49.dp + navBarInset).toPx() }

            val bottomBarTranslationY by animateFloatAsState(
                targetValue = if (showBottomBar) 0f else bottomBarHeightPx,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                label = "bottomNavTranslation",
            )

            // Permanent solid system navigation bar pinned at bottom edge
            if (navBarInset > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(navBarInset)
                        .background(LumioTheme.colors.background),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { translationY = bottomBarTranslationY },
            ) {
                val currentTab = tabs[pagerState.currentPage]
                LumioBottomNavigation(
                    currentDestination = currentTab,
                    onNavigateToDestination = { destination ->
                        val targetIndex = tabs.indexOf(destination)
                        if (targetIndex >= 0) {
                            previousPage = pagerState.currentPage
                            coroutineScope.launch {
                                pagerState.scrollToPage(targetIndex)
                            }
                        }
                    },
                    profileAvatarId = userPreferences.profile.avatarId,
                    profileCustomAvatarUri = userPreferences.profile.customAvatarUri,
                )
            }
        }
    }
}
