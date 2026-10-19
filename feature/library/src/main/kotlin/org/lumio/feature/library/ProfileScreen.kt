package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.profile.CircularAvatarView
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.profile.ProfileIdentity
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = userDataRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences(),
        )

    init {
        viewModelScope.launch {
            val cached = userDataRepository.getCachedPreferences()
            if (cached.profile.username.isBlank()) {
                val randomName = ProfileIdentity.generateRandomUsername()
                val randomAvatar = ProfileIdentity.generateRandomAvatarId()
                userDataRepository.updateProfile(randomName, randomAvatar)
            }
        }
    }

    fun updateProfile(username: String, avatarId: String, customAvatarUri: String? = null) {
        viewModelScope.launch {
            userDataRepository.updateProfile(username.trim(), avatarId, customAvatarUri)
        }
    }

    fun setCustomAccentColor(hex: String?) {
        viewModelScope.launch {
            userDataRepository.setCustomAccentColor(hex)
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
}

@Composable
fun ProfileRoute(
    onPlaylistsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onPlayStream: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()

    ProfileScreen(
        preferences = prefs,
        onUpdateProfile = viewModel::updateProfile,
        onSetCustomAccentColor = viewModel::setCustomAccentColor,
        onSetCustomBackground = viewModel::setCustomBackground,
        onSetBackgroundDimLevel = viewModel::setBackgroundDimLevel,
        onPlaylistsClick = onPlaylistsClick,
        onFavoritesClick = onFavoritesClick,
        onHistoryClick = onHistoryClick,
        onSettingsClick = onSettingsClick,
        onPlayStream = onPlayStream,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    onUpdateProfile: (username: String, avatarId: String, customAvatarUri: String?) -> Unit,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onPlaylistsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onPlayStream: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showStreamDialog by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showMakeLumioYourOwnSheet by remember { mutableStateOf(false) }

    val username = preferences.profile.username.ifBlank { "Lumio User" }
    val avatarId = preferences.profile.avatarId.ifBlank { "avatar_1" }
    val customAvatarUri = preferences.profile.customAvatarUri

    if (showMakeLumioYourOwnSheet) {
        MakeLumioYourOwnSheet(
            preferences = preferences,
            onSetCustomAccentColor = onSetCustomAccentColor,
            onSetCustomBackground = onSetCustomBackground,
            onSetBackgroundDimLevel = onSetBackgroundDimLevel,
            onDismiss = { showMakeLumioYourOwnSheet = false },
        )
    }

    if (showStreamDialog) {
        NetworkStreamDialog(
            onDismiss = { showStreamDialog = false },
            onPlayStream = { mediaItem ->
                showStreamDialog = false
                onPlayStream(mediaItem)
            },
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
            .background(LumioTheme.colors.background),
    ) {
        LumioTopBar(
            title = "Profile",
            subtitle = "Your local media persona",
            actions = {
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Persona Card
            item {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = LumioTheme.colors.surfaceContainer,
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularAvatarView(
                            avatarId = avatarId,
                            customAvatarUri = customAvatarUri,
                            size = 56.dp,
                            showBorderRing = true,
                            ringColor = Color.White.copy(alpha = 0.4f),
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = username,
                                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Offline Persona • 100% Private",
                                style = LumioTheme.typography.bodySmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        IconButton(
                            onClick = { showEditProfileSheet = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF202024))
                                .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(6.dp)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profile",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Dedicated Streaming Section with prominent "+ New Stream"
            item {
                Text(
                    text = "STREAMING",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )

                Surface(
                    onClick = { showStreamDialog = true },
                    shape = RoundedCornerShape(6.dp),
                    color = LumioTheme.colors.surfaceContainer,
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF202024))
                                .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = Color(0xFFF4F4F5),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "+ New Stream",
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Stream live network URLs (HLS, RTSP, M3U, MP4)",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            // Collections Hub (Playlists, Favorites, History)
            item {
                Text(
                    text = "COLLECTIONS",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = LumioTheme.colors.surfaceContainer,
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        ProfileHubItem(
                            icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                            title = "Playlists",
                            subtitle = "Custom video & audio collections",
                            onClick = onPlaylistsClick,
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = 0.5.dp)

                        ProfileHubItem(
                            icon = Icons.Default.Favorite,
                            title = "Favorites",
                            subtitle = "Starred media items",
                            onClick = onFavoritesClick,
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = 0.5.dp)

                        ProfileHubItem(
                            icon = Icons.Default.History,
                            title = "History",
                            subtitle = "Recently watched & played media",
                            onClick = onHistoryClick,
                        )
                    }
                }
            }

            // Preferences (Studio Customizer & Settings)
            item {
                Text(
                    text = "PREFERENCES",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = LumioTheme.colors.surfaceContainer,
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        ProfileHubItem(
                            icon = Icons.Default.Palette,
                            title = "Studio Customizer",
                            subtitle = "Bespoke accents, gradients & backdrops",
                            onClick = { showMakeLumioYourOwnSheet = true },
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = 0.5.dp)

                        ProfileHubItem(
                            icon = Icons.Default.Settings,
                            title = "Settings",
                            subtitle = "Playback, gestures, decoders, and appearance",
                            onClick = onSettingsClick,
                        )
                    }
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
private fun ProfileHubItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF202024))
                .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFF4F4F5),
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(13.dp),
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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedCustomUri = uri.toString()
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Edit Profile",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Personalize your local offline identity",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant,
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
                        ringColor = Color.White,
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
                            .background(Color(0xFF27272A))
                            .border(0.6.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Pick Photo",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Name Field + Randomizer Button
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
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedLabelColor = Color.White,
                        cursorColor = Color.White,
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
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF202024))
                        .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = "Generate Random Name",
                        tint = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Choose Persona Avatar",
                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurfaceVariant,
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
                            .border(
                                width = if (isSelected) 2.dp else 0.8.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.15f),
                                shape = CircleShape,
                            )
                            .clickable {
                                selectedAvatarId = preset.id
                                selectedCustomUri = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularAvatarView(
                            avatarId = preset.id,
                            size = 50.dp,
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
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                    modifier = Modifier.weight(1.5f),
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
