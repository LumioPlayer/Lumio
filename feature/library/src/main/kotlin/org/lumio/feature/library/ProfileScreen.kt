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
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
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
        LibraryStats(
            totalMediaCount = all.size,
            videoCount = all.count { it.isVideo },
            audioCount = all.count { it.isAudio },
            favoriteCount = favs.size,
            playlistCount = playlists.size,
            historyCount = history.size,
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
            onDismiss = { showEditProfileSheet = false },
            onSave = { newName, newAvatarId, newCustomUri ->
                onUpdateProfile(newName, newAvatarId, newCustomUri)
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
            // Instagram-style Profile Header (Direct on background, no card container, no edit container)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularAvatarView(
                        avatarId = avatarId,
                        customAvatarUri = customAvatarUri,
                        size = 64.dp,
                        showBorderRing = true,
                        ringColor = LumioTheme.colors.outlineVariant,
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = username,
                            style = LumioTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                            ),
                            color = LumioTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Offline Persona • 100% Private",
                            style = LumioTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    }

                    // Direct uncontained edit action
                    IconButton(
                        onClick = { showEditProfileSheet = true },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profile",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Quick Insights / Library Stats Card
            item {
                Surface(
                    shape = LumioTheme.customShapes.cardLarge,
                    color = LumioTheme.colors.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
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
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            // 1. Streaming Section (SettingsGroup style, no weird borders)
            item {
                ProfileSectionGroup(header = "Streaming") {
                    ProfileClickableItem(
                        icon = Icons.Default.Language,
                        title = "+ New Stream",
                        subtitle = "Stream live network URLs (HLS, RTSP, M3U, MP4)",
                        onClick = { showStreamDialog = true },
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
                        Text(
                            text = "RECENT STREAMS",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp,
                                fontSize = 11.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            items(preferences.profile.recentStreams, key = { it }) { streamUrl ->
                                val isM3u = streamUrl.contains(".m3u", ignoreCase = true)
                                val icon = if (isM3u) Icons.Default.LiveTv else Icons.Default.Language
                                val title = remember(streamUrl) {
                                    try {
                                        val uri = android.net.Uri.parse(streamUrl)
                                        val segment = uri.lastPathSegment
                                        if (!segment.isNullOrBlank()) {
                                            segment.substringBeforeLast('.').ifBlank { segment }
                                        } else {
                                            uri.host ?: streamUrl
                                        }
                                    } catch (_: Throwable) {
                                        streamUrl.substringAfterLast('/').substringBeforeLast('.').ifBlank { streamUrl }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = LumioTheme.colors.surfaceContainerLow,
                                    modifier = Modifier
                                        .widthIn(min = 140.dp, max = 220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onPlayStream(
                                                MediaItem(
                                                    id = streamUrl,
                                                    title = title,
                                                    uri = streamUrl,
                                                    path = streamUrl,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileBottomSheet(
    currentUsername: String,
    currentAvatarId: String,
    currentCustomUri: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, avatarId: String, customUri: String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputName by remember { mutableStateOf(currentUsername) }
    var selectedAvatarId by remember { mutableStateOf(currentAvatarId) }
    var selectedCustomUri by remember { mutableStateOf(currentCustomUri) }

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

            // Avatar Preview + Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    CircularAvatarView(
                        avatarId = selectedAvatarId,
                        customAvatarUri = selectedCustomUri,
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
                            onSave(inputName, selectedAvatarId, selectedCustomUri)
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

