package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import org.lumio.core.designsystem.component.profile.AvatarFrames
import org.lumio.core.designsystem.component.profile.AvatarFrameDecoration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.profile.CircularAvatarView
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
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
    onPlayStream: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val stats by viewModel.libraryStats.collectAsStateWithLifecycle()

    ProfileScreen(
        preferences = prefs,
        stats = stats,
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
    onPlayStream: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showStreamDialog by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }

    val username = preferences.profile.username.ifBlank { "Lumio User" }
    val avatarId = preferences.profile.avatarId.ifBlank { "avatar_1" }
    val customAvatarUri = preferences.profile.customAvatarUri

    if (showStreamDialog) {
        NetworkStreamDialog(
            recentStreams = preferences.profile.recentStreams,
            onDismiss = { showStreamDialog = false },
            onPlayStream = { mediaItem: MediaItem ->
                showStreamDialog = false
                onPlayStream(mediaItem)
            },
            onSaveRecentStream = onSaveRecentStream,
            onRemoveRecentStream = onRemoveRecentStream,
        )
    }

    if (showEditProfileSheet) {
        EditProfileBottomSheet(
            currentUsername = username,
            currentAvatarId = avatarId,
            currentCustomUri = customAvatarUri,
            currentFrameId = preferences.profile.avatarFrameId,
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
            subtitle = "Your local media persona",
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Cover Image Banner & Overlapping Profile Header
            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                val coverPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        val saved = org.lumio.core.platform.storage.WallpaperStorageHelper.saveCustomCover(context, uri)
                        onSetCoverImageUri(saved ?: uri.toString())
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 1. Cover Banner (165dp height)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            LumioTheme.colors.primary.copy(alpha = 0.50f),
                                            Color(0xFF221E36),
                                            Color(0xFF13111C),
                                        )
                                    )
                                ),
                        ) {
                            if (!preferences.profile.coverImageUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = preferences.profile.coverImageUri,
                                    contentDescription = "Profile Cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Dark overlay gradient for legibility
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.68f),
                                            )
                                        )
                                    ),
                            )

                            // Quick Cover Edit Action (Bottom right of cover)
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        coverPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = "Cover Image",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (preferences.profile.coverImageUri != null) "Edit Cover" else "Add Cover",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        // Spacing for avatar overlap
                        Spacer(modifier = Modifier.height(36.dp))

                        // User metadata row below cover
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = username,
                                    style = LumioTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                    ),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val currentFrame = AvatarFrames.getPreset(preferences.profile.avatarFrameId)
                                    if (currentFrame != AvatarFrames.NONE) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = LumioTheme.colors.primary.copy(alpha = 0.15f),
                                            modifier = Modifier.padding(end = 8.dp),
                                        ) {
                                            Text(
                                                text = currentFrame.name,
                                                style = LumioTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 10.5.sp,
                                                ),
                                                color = LumioTheme.colors.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Offline Persona • 100% Private",
                                        style = LumioTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                        ),
                                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                                    )
                                }
                            }

                            // Edit Profile Action
                            IconButton(
                                onClick = { showEditProfileSheet = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(LumioTheme.colors.surfaceContainerLow),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Profile",
                                    tint = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    // 2. Avatar overlapping bottom of cover (offset)
                    Box(
                        modifier = Modifier
                            .padding(start = 14.dp)
                            .offset(y = 120.dp),
                    ) {
                        CircularAvatarView(
                            avatarId = avatarId,
                            customAvatarUri = customAvatarUri,
                            frameId = preferences.profile.avatarFrameId,
                            size = 72.dp,
                            showBorderRing = true,
                            ringColor = LumioTheme.colors.background,
                        )
                    }
                }
            }

            // Quick Insights / Bento Stats Showcase
            item {
                ProfileBentoStatsSection(
                    stats = stats,
                    onPlaylistsClick = onPlaylistsClick,
                    onFavoritesClick = onFavoritesClick,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // 1. Streaming Section (SettingsGroup style, no weird borders)
            item {
                ProfileSectionGroup(header = "Streaming") {
                    ProfileClickableItem(
                        icon = Icons.Default.Language,
                        title = "Network Streams Hub",
                        subtitle = "Live feeds, IPTV playlists & direct streaming",
                        onClick = onStreamClick,
                    )
                }
            }

            // Recent Streams Section
            if (preferences.profile.recentStreams.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "RECENT STREAMS",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.8.sp,
                                    fontSize = 11.sp,
                                ),
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                            Text(
                                text = "View all",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.clickable(onClick = onStreamClick),
                            )
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            items(preferences.profile.recentStreams, key = { it }) { streamUrl ->
                                val parsedStream = remember(streamUrl) {
                                    org.lumio.core.model.media.SavedStream.fromSerialized(streamUrl)
                                }
                                val isM3u = parsedStream.protocol.contains("IPTV", ignoreCase = true) ||
                                    parsedStream.url.contains(".m3u", ignoreCase = true)
                                val icon = if (isM3u) Icons.Default.LiveTv else Icons.Default.Language
                                val title = parsedStream.displayTitle

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = LumioTheme.colors.surfaceContainerLow,
                                    modifier = Modifier
                                        .widthIn(min = 140.dp, max = 220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onPlayStream(
                                                MediaItem(
                                                    id = parsedStream.url,
                                                    title = title,
                                                    uri = parsedStream.url,
                                                    path = parsedStream.url,
                                                    mimeType = "video/*",
                                                ),
                                            )
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = title,
                                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = LumioTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onRemoveRecentStream(streamUrl) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove stream",
                                                tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Collections Section
            item {
                ProfileSectionGroup(header = "Collections") {
                    ProfileClickableItem(
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                        title = "Playlists",
                        subtitle = "Custom video & audio collections",
                        onClick = onPlaylistsClick,
                    )
                    ProfileDivider()
                    ProfileClickableItem(
                        icon = Icons.Default.Favorite,
                        title = "Favorites",
                        subtitle = "Starred media items",
                        onClick = onFavoritesClick,
                    )
                    ProfileDivider()
                    ProfileClickableItem(
                        icon = Icons.Default.History,
                        title = "History",
                        subtitle = "Recently watched & played media",
                        onClick = onHistoryClick,
                    )
                }
            }

            // 3. Preferences Section (Customizer & Settings)
            item {
                ProfileSectionGroup(header = "Preferences") {
                    ProfileClickableItem(
                        icon = Icons.Default.Palette,
                        title = "Customizer",
                        subtitle = "Accent, folder & background palette",
                        onClick = onCustomizeClick,
                    )
                    ProfileDivider()
                    ProfileClickableItem(
                        icon = Icons.Default.Settings,
                        title = "Settings",
                        subtitle = "Audio, video, gestures & storage",
                        onClick = onSettingsClick,
                    )
                }
            }

            // Bottom spacing for bottom bar
            item {
                Spacer(modifier = Modifier.height(120.dp))
            }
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
private fun ProfileClickableItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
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
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.size(12.dp),
        )
    }
}

fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return if (gb >= 1.0) {
        String.format(java.util.Locale.US, "%.1f GB", gb)
    } else {
        String.format(java.util.Locale.US, "%.0f MB", mb)
    }
}

fun formatPlayTime(ms: Long): String {
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

@Composable
private fun ProfileBentoStatsSection(
    stats: LibraryStats,
    onPlaylistsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        // Upper Bento Row: Total Watch Time & Storage Handled
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Watch Time Tile
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LumioTheme.colors.surfaceContainerLow,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(LumioTheme.colors.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Play Time",
                            style = LumioTheme.typography.labelSmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formatPlayTime(stats.totalWatchTimeMs),
                        style = LumioTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        ),
                        color = LumioTheme.colors.onSurface,
                    )
                }
            }

            // Storage Footprint Tile
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LumioTheme.colors.surfaceContainerLow,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.SdStorage,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Storage Handled",
                            style = LumioTheme.typography.labelSmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formatStorageSize(stats.totalStorageBytes),
                        style = LumioTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        ),
                        color = LumioTheme.colors.onSurface,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Lower Bento Card: Counts & Format Distribution Bar
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = LumioTheme.colors.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "LIBRARY OVERVIEW",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            fontSize = 11.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                    Text(
                        text = "${stats.totalMediaCount} items total",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Ratio bar
                val totalCount = (stats.videoCount + stats.audioCount).coerceAtLeast(1)
                val videoWeight = (stats.videoCount.toFloat() / totalCount).coerceIn(0.05f, 0.95f)
                val audioWeight = 1f - videoWeight

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(LumioTheme.colors.surfaceContainerHighest),
                ) {
                    if (stats.videoCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(videoWeight)
                                .fillMaxHeight()
                                .background(LumioTheme.colors.primary),
                        )
                    }
                    if (stats.audioCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(if (stats.videoCount > 0) audioWeight else 1f)
                                .fillMaxHeight()
                                .background(Color(0xFF00E5FF)),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Counts row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProfileStatItem(
                        count = stats.videoCount,
                        label = "Videos",
                        icon = Icons.Default.VideoLibrary,
                    )
                    ProfileStatDivider()
                    ProfileStatItem(
                        count = stats.audioCount,
                        label = "Audio",
                        icon = Icons.Default.MusicNote,
                    )
                    ProfileStatDivider()
                    ProfileStatItem(
                        count = stats.favoriteCount,
                        label = "Favorites",
                        icon = Icons.Default.Favorite,
                        onClick = onFavoritesClick,
                    )
                    ProfileStatDivider()
                    ProfileStatItem(
                        count = stats.playlistCount,
                        label = "Playlists",
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                        onClick = onPlaylistsClick,
                    )
                }

                // Media Persona Badges row
                val showBadges = stats.has4kMedia || stats.audioCount > 0 || stats.videoCount >= 5
                if (showBadges) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (stats.has4kMedia) {
                            PersonaBadge(label = "4K HDR Enthusiast", icon = Icons.Default.WorkspacePremium, color = Color(0xFFFFD700))
                        }
                        if (stats.audioCount > 0) {
                            PersonaBadge(label = "Audiophile", icon = Icons.Default.MusicNote, color = Color(0xFF00E5FF))
                        }
                        if (stats.videoCount >= 5) {
                            PersonaBadge(label = "Cinephile", icon = Icons.Default.VideoLibrary, color = LumioTheme.colors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonaBadge(
    label: String,
    icon: ImageVector,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                color = color,
            )
        }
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
    var selectedFrameId by remember { mutableStateOf(currentFrameId) }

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

            // Avatar Preview + Photo Picker (with Live Selected Frame Animation!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    CircularAvatarView(
                        avatarId = selectedAvatarId,
                        customAvatarUri = selectedCustomUri,
                        frameId = selectedFrameId,
                        size = 80.dp,
                        showBorderRing = true,
                        ringColor = LumioTheme.colors.outlineVariant,
                    )
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(LumioTheme.colors.surfaceContainerHighest),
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

            // Name Field + Anime Name Randomizer Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = inputName,
                    onValueChange = { inputName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumioTheme.colors.primary,
                        unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                        focusedLabelColor = LumioTheme.colors.primary,
                        cursorColor = LumioTheme.colors.primary,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(10.dp))
                IconButton(
                    onClick = {
                        inputName = ProfileIdentity.generateRandomUsername()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerLow),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = "Generate Anime Name",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "ANIMATED AVATAR FRAME (DISCORD STYLE)",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Avatar Frames Carousel with Live Mini-Previews
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(AvatarFrames.ALL, key = { it.id }) { frame ->
                    val isSelected = selectedFrameId.equals(frame.id, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.15f) else LumioTheme.colors.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.5.dp,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .widthIn(min = 96.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedFrameId = frame.id },
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AvatarFrameDecoration(
                                frameId = frame.id,
                                size = 36.dp,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(LumioTheme.colors.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = frame.name,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                ),
                                color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                maxLines = 1,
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

            // Avatar Presets Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(ProfileIdentity.Presets, key = { it.id }) { preset ->
                    val isSelected = selectedAvatarId == preset.id && selectedCustomUri == null
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .clickable {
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

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }

                Button(
                    onClick = {
                        if (inputName.isNotBlank()) {
                            onSave(inputName, selectedAvatarId, selectedCustomUri, selectedFrameId)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp),
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileStatItem(
    count: Int,
    label: String,
    icon: ImageVector,
    onClick: (() -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .then(if (onClick != null) Modifier.clip(LumioTheme.customShapes.control).clickable { onClick() } else Modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LumioTheme.colors.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$count",
            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = LumioTheme.colors.onSurface,
        )
        Text(
            text = label,
            style = LumioTheme.typography.labelSmall,
            color = LumioTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProfileStatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
    )
}

