package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.filled.Language
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.model.playback.PlaybackPosition
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.common.util.FileSizeFormatter
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.profile.CircularAvatarView
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.tactilePressEffect
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.profile.ProfileIdentity
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

data class LibraryStats(
    val totalMediaCount: Int = 0,
    val videoCount: Int = 0,
    val audioCount: Int = 0,
    val favoriteCount: Int = 0,
    val playlistCount: Int = 0,
    val historyCount: Int = 0,
    val totalWatchTimeMs: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val has4kMedia: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = userDataRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences(),
        )

    val libraryStats: StateFlow<LibraryStats> = combine(
        mediaRepository.getAllMedia(),
        mediaRepository.getFavorites(),
        mediaRepository.getPlaylists(),
        mediaRepository.getWatchHistory(),
    ) { all, favs, playlists, history ->
        val totalWatchTime = history.sumOf { it.durationMs }
        val totalStorage = all.sumOf { it.sizeBytes }
        val has4k = all.any { it.isVideo && ((it.width ?: 0) >= 3840 || (it.height ?: 0) >= 2160) }
        LibraryStats(
            totalMediaCount = all.size,
            videoCount = all.count { it.isVideo },
            audioCount = all.count { it.isAudio },
            favoriteCount = favs.size,
            playlistCount = playlists.size,
            historyCount = history.size,
            totalWatchTimeMs = totalWatchTime,
            totalStorageBytes = totalStorage,
            has4kMedia = has4k,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryStats(),
    )

    val recentWatchHistory: StateFlow<List<MediaItem>> = mediaRepository.getWatchHistory()
        .map { it.take(8) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val playbackPositions: StateFlow<Map<String, PlaybackPosition>> = mediaRepository.getAllPlaybackPositions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    init {
        viewModelScope.launch {
            val cached = userDataRepository.getCachedPreferences()
            if (cached.profile.username.isBlank()) {
                val stableAvatar = cached.profile.avatarId.ifBlank { "avatar_1" }
                userDataRepository.updateProfile("Lumio User", stableAvatar)
            }
        }
    }

    fun updateProfile(username: String, avatarId: String, customAvatarUri: String? = null) {
        viewModelScope.launch {
            userDataRepository.updateProfile(username.trim(), avatarId, customAvatarUri)
        }
    }

    fun setCoverImageUri(uri: String?) {
        viewModelScope.launch {
            userDataRepository.setCoverImageUri(uri)
        }
    }

    fun setAvatarFrameId(frameId: String) {
        viewModelScope.launch {
            userDataRepository.setAvatarFrameId(frameId)
        }
    }

    fun addRecentStream(url: String) {
        viewModelScope.launch {
            userDataRepository.addRecentStream(url)
        }
    }

    fun removeRecentStream(url: String) {
        viewModelScope.launch {
            userDataRepository.removeRecentStream(url)
        }
    }

    fun setCustomAccentColor(hex: String?) {
        viewModelScope.launch {
            userDataRepository.setCustomAccentColor(hex)
        }
    }

    fun setCustomFolderColor(hex: String?) {
        viewModelScope.launch {
            userDataRepository.setCustomFolderColor(hex)
        }
    }

    fun setCustomBackground(uri: String?, gradientPreset: String?, dimLevel: Float) {
        viewModelScope.launch {
            userDataRepository.setCustomBackground(uri, gradientPreset, dimLevel)
        }
    }

    fun setBackgroundDimLevel(dimLevel: Float) {
        viewModelScope.launch {
            userDataRepository.setBackgroundDimLevel(dimLevel)
        }
    }

    fun setTheme(theme: org.lumio.data.datastore.model.ThemeConfig) {
        viewModelScope.launch {
            userDataRepository.setTheme(theme)
        }
    }
}

@Composable
fun ProfileRoute(
    onPlaylistsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCustomizeClick: () -> Unit = {},
    onStreamClick: () -> Unit = {},
    onPlayStream: (MediaItem) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val stats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentWatchHistory.collectAsStateWithLifecycle()
    val playbackPositions by viewModel.playbackPositions.collectAsStateWithLifecycle()

    ProfileScreen(
        preferences = prefs,
        stats = stats,
        recentHistory = recentHistory,
        playbackPositions = playbackPositions,
        onUpdateProfile = viewModel::updateProfile,
        onSetCoverImageUri = viewModel::setCoverImageUri,
        onSetAvatarFrameId = viewModel::setAvatarFrameId,
        onSaveRecentStream = viewModel::addRecentStream,
        onRemoveRecentStream = viewModel::removeRecentStream,
        onSetCustomAccentColor = viewModel::setCustomAccentColor,
        onSetCustomFolderColor = viewModel::setCustomFolderColor,
        onSetCustomBackground = viewModel::setCustomBackground,
        onSetBackgroundDimLevel = viewModel::setBackgroundDimLevel,
        onSetThemeMode = viewModel::setTheme,
        onPlaylistsClick = onPlaylistsClick,
        onFavoritesClick = onFavoritesClick,
        onHistoryClick = onHistoryClick,
        onSettingsClick = onSettingsClick,
        onCustomizeClick = onCustomizeClick,
        onStreamClick = onStreamClick,
        onPlayStream = onPlayStream,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    stats: LibraryStats = LibraryStats(),
    recentHistory: List<MediaItem> = emptyList(),
    playbackPositions: Map<String, PlaybackPosition> = emptyMap(),
    onUpdateProfile: (username: String, avatarId: String, customAvatarUri: String?) -> Unit,
    onSetCoverImageUri: (String?) -> Unit = {},
    onSetAvatarFrameId: (String) -> Unit = {},
    onSaveRecentStream: (String) -> Unit = {},
    onRemoveRecentStream: (String) -> Unit = {},
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomFolderColor: (String?) -> Unit,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetThemeMode: (org.lumio.data.datastore.model.ThemeConfig) -> Unit = {},
    onPlaylistsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCustomizeClick: () -> Unit = {},
    onStreamClick: () -> Unit = {},
    onPlayStream: (MediaItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showEditProfileSheet by remember { mutableStateOf(false) }

    val username = preferences.profile.username.ifBlank { "Lumio User" }
    val avatarId = preferences.profile.avatarId.ifBlank { "avatar_1" }
    val customAvatarUri = preferences.profile.customAvatarUri
    val avatarFrameId = preferences.profile.avatarFrameId

    if (showEditProfileSheet) {
        EditProfileBottomSheet(
            currentUsername = username,
            currentAvatarId = avatarId,
            currentCustomUri = customAvatarUri,
            currentFrameId = avatarFrameId,
            onDismiss = { showEditProfileSheet = false },
            onSave = { newName, newAvatarId, newCustomUri, newFrameId ->
                onUpdateProfile(newName, newAvatarId, newCustomUri)
                onSetAvatarFrameId(newFrameId)
                showEditProfileSheet = false
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
        LumioTopBar(
            title = "Profile",
            subtitle = null,
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 16.dp + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
            ) {
            // 1. Sleek Modern Media Profile Hub Header
            item(key = "profile_header") {
                ModernProfileHeader(
                    username = username,
                    avatarId = avatarId,
                    customAvatarUri = customAvatarUri,
                    stats = stats,
                    onEditClick = { showEditProfileSheet = true },
                    onCustomizeClick = onCustomizeClick,
                    onSettingsClick = onSettingsClick,
                )
            }

            // 2. Recent Watch History Rail (YouTube style media showcase, shown only when history exists)
            if (recentHistory.isNotEmpty()) {
                item(key = "history_rail") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 18.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "History",
                                style = LumioTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                ),
                                color = LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = "View all",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onHistoryClick() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            items(recentHistory, key = { it.id }, contentType = { "history_item" }) { item ->
                                MediaCard(
                                    mediaItem = item,
                                    onClick = onPlayStream,
                                    position = playbackPositions[item.id],
                                    format = CardFormat.LANDSCAPE,
                                    modifier = Modifier.width(170.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Collections Group (Playlists, Favorites, Watch History, Network Streams)
            item(key = "collections_group") {
                ProfileSectionGroup(header = "Collections") {
                    ProfileRowItem(
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                        title = "Playlists",
                        count = stats.playlistCount,
                        onClick = onPlaylistsClick,
                    )
                    ProfileDivider()
                    ProfileRowItem(
                        icon = Icons.Default.Favorite,
                        title = "Favorites",
                        count = stats.favoriteCount,
                        onClick = onFavoritesClick,
                    )
                    ProfileDivider()
                    ProfileRowItem(
                        icon = Icons.Default.History,
                        title = "Watch History",
                        count = stats.historyCount,
                        onClick = onHistoryClick,
                    )
                    ProfileDivider()
                    ProfileRowItem(
                        icon = Icons.Default.Language,
                        title = "Network Streams",
                        subtitle = "Live feeds, IPTV & direct links",
                        onClick = onStreamClick,
                    )
                }
            }

            item(key = "sikkim_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp, bottom = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "#MadeWith",
                            style = LumioTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                letterSpacing = 0.5.sp,
                            ),
                            color = Color(0xFFE4E4E7),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Love",
                            tint = Color(0xFF22C55E),
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "InSikkim",
                            style = LumioTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                letterSpacing = 0.5.sp,
                            ),
                            color = Color(0xFFE4E4E7),
                        )
                    }
                }
            }

            // Bottom navigation bar clearance
            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
}

@Composable
private fun ProfileActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = LumioTheme.colors.surfaceContainerHigh,
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .tactilePressEffect(interactionSource, LumioMotion.ButtonPressScale),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                ),
                color = LumioTheme.colors.onSurface,
            )
        }
    }
}

@Composable
private fun ModernProfileHeader(
    username: String,
    avatarId: String,
    customAvatarUri: String?,
    stats: LibraryStats,
    onEditClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .border(
                        width = 2.dp,
                        color = LumioTheme.colors.primary,
                        shape = CircleShape,
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularAvatarView(
                    avatarId = avatarId,
                    customAvatarUri = customAvatarUri,
                    frameId = "none",
                    size = 62.dp,
                    showBorderRing = false,
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = username,
                    style = LumioTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                    ),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = "Lumio Media Hub • ${stats.totalMediaCount} items in library"
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProfileActionButton(
                text = "Edit Profile",
                onClick = onEditClick,
                modifier = Modifier.weight(1f),
            )
            ProfileActionButton(
                text = "Customizer",
                onClick = onCustomizeClick,
                modifier = Modifier.weight(1f),
            )
            ProfileActionButton(
                text = "Settings",
                onClick = onSettingsClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}


@Composable
private fun ProfileSectionGroup(
    header: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = header.uppercase(),
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp,
                fontSize = 11.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LumioTheme.colors.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(
        color = LumioTheme.colors.outlineVariant.copy(alpha = 0.15f),
        thickness = 0.5.dp,
    )
}

@Composable
private fun ProfileRowItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String = "",
    count: Int? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .tactilePressEffect(interactionSource, LumioMotion.ItemPressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LumioTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = LumioTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                ),
                color = LumioTheme.colors.onSurface,
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.70f),
                )
            }
        }

        if (count != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Text(
                    text = "$count",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
            Spacer(modifier = Modifier.width(8.dp))
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.30f),
            modifier = Modifier.size(12.dp),
        )
    }
}

data class HairlineRingOption(
    val id: String,
    val label: String,
    val color: Color?,
)

val HairlineRingOptions = listOf(
    HairlineRingOption("none", "None", null),
    HairlineRingOption("blue", "Primary", null),
    HairlineRingOption("silver", "Silver", Color(0xFFD4D4D8)),
    HairlineRingOption("gold", "Gold", Color(0xFFFFD700)),
)

fun mapLegacyFrameId(frameId: String): String {
    return when (frameId.lowercase()) {
        "blue" -> "blue"
        "silver" -> "silver"
        "gold" -> "gold"
        else -> "none"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileBottomSheet(
    currentUsername: String,
    currentAvatarId: String,
    currentCustomUri: String?,
    currentFrameId: String,
    onDismiss: () -> Unit,
    onSave: (name: String, avatarId: String, customUri: String?, frameId: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputName by remember { mutableStateOf(currentUsername) }
    var selectedAvatarId by remember { mutableStateOf(currentAvatarId) }
    var selectedCustomUri by remember { mutableStateOf(currentCustomUri) }
    var selectedRingId by remember { mutableStateOf(mapLegacyFrameId(currentFrameId)) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val saved = org.lumio.core.platform.storage.WallpaperStorageHelper.saveCustomAvatar(context, uri)
            selectedCustomUri = saved ?: uri.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumioTheme.colors.surfaceContainer,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = "Edit Profile",
                style = LumioTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                ),
                color = LumioTheme.colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Personalize your local offline identity",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
            )

            Spacer(modifier = Modifier.height(20.dp))

            val previewRingColor = when (selectedRingId.lowercase()) {
                "blue" -> LumioTheme.colors.primary
                "silver" -> Color(0xFFD4D4D8)
                "gold" -> Color(0xFFFFD700)
                else -> Color.Transparent
            }
            val previewHasRing = selectedRingId.lowercase() in listOf("blue", "silver", "gold")

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    CircularAvatarView(
                        avatarId = selectedAvatarId,
                        customAvatarUri = selectedCustomUri,
                        frameId = "none",
                        size = 80.dp,
                        showBorderRing = previewHasRing,
                        ringColor = previewRingColor,
                    )
                    val cameraInteractionSource = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(LumioTheme.colors.surfaceContainerHighest)
                            .tactilePressEffect(cameraInteractionSource, LumioMotion.ButtonPressScale),
                        interactionSource = cameraInteractionSource,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Pick Photo",
                            tint = LumioTheme.colors.onSurface,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LumioTheme.colors.surfaceContainerLow)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (inputName.isEmpty()) {
                    Text(
                        text = "Display Name",
                        style = LumioTheme.typography.bodyLarge,
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.45f),
                    )
                }
                BasicTextField(
                    value = inputName,
                    onValueChange = { inputName = it },
                    singleLine = true,
                    textStyle = LumioTheme.typography.bodyLarge.copy(
                        color = LumioTheme.colors.onSurface,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(LumioTheme.colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "HAIRLINE RING",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                HairlineRingOptions.forEach { option ->
                    val isSelected = selectedRingId.equals(option.id, ignoreCase = true)
                    val ringEffectiveColor = when (option.id) {
                        "blue" -> LumioTheme.colors.primary
                        "silver" -> Color(0xFFD4D4D8)
                        "gold" -> Color(0xFFFFD700)
                        else -> null
                    }
                    val optionInteractionSource = remember { MutableInteractionSource() }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            LumioTheme.colors.surfaceContainerHigh
                        } else {
                            LumioTheme.colors.surfaceContainerLow
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .tactilePressEffect(optionInteractionSource, LumioMotion.ButtonPressScale)
                            .clickable(
                                interactionSource = optionInteractionSource,
                                indication = null,
                            ) {
                                selectedRingId = option.id
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (ringEffectiveColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(ringEffectiveColor),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = option.label,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                ),
                                color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "PERSONA AVATAR",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(ProfileIdentity.Presets, key = { it.id }, contentType = { "preset_item" }) { preset ->
                    val isSelected = selectedAvatarId == preset.id && selectedCustomUri == null
                    val presetInteractionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .tactilePressEffect(presetInteractionSource, LumioMotion.ButtonPressScale)
                            .clickable(
                                interactionSource = presetInteractionSource,
                                indication = null,
                            ) {
                                selectedAvatarId = preset.id
                                selectedCustomUri = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularAvatarView(
                            avatarId = preset.id,
                            size = 50.dp,
                            showBorderRing = isSelected,
                            ringColor = LumioTheme.colors.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val cancelInteractionSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tactilePressEffect(cancelInteractionSource, LumioMotion.ButtonPressScale),
                    interactionSource = cancelInteractionSource,
                ) {
                    Text(
                        text = "Cancel",
                        color = LumioTheme.colors.onSurfaceVariant,
                        style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                val saveInteractionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        if (inputName.isNotBlank()) {
                            onSave(inputName, selectedAvatarId, selectedCustomUri, selectedRingId)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .tactilePressEffect(saveInteractionSource, LumioMotion.ButtonPressScale),
                    interactionSource = saveInteractionSource,
                ) {
                    Text(
                        text = "Save Changes",
                        style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
