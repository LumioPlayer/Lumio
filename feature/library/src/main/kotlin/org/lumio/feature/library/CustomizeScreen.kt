package org.lumio.feature.library

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Button
import android.os.Build
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.component.wallpaper.LumioWallpaperPresets
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.platform.storage.WallpaperStorageHelper
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

data class AccentPreset(
    val hex: String,
    val name: String,
    val color: Color,
)

val AvailableAccents = listOf(
    AccentPreset("#3B82F6", "Electric Blue", Color(0xFF3B82F6)),
    AccentPreset("#FF2A6D", "Neon Pink", Color(0xFFFF2A6D)),
    AccentPreset("#10B981", "Emerald Mint", Color(0xFF10B981)),
    AccentPreset("#00E5FF", "Cyan Glow", Color(0xFF00E5FF)),
    AccentPreset("#F59E0B", "Amber Gold", Color(0xFFF59E0B)),
    AccentPreset("#8B5CF6", "Royal Violet", Color(0xFF8B5CF6)),
    AccentPreset("#F43F5E", "Rose Quartz", Color(0xFFF43F5E)),
    AccentPreset("#FFFFFF", "Monochrome", Color(0xFFFFFFFF)),
)

data class FolderColorPreset(
    val hex: String?,
    val name: String,
    val color: Color,
)

val AvailableFolderColors = listOf(
    FolderColorPreset(null, "Default Zinc", Color(0xFF71717A)),
    FolderColorPreset("#F59E0B", "Amber Gold", Color(0xFFF59E0B)),
    FolderColorPreset("#3B82F6", "Electric Blue", Color(0xFF3B82F6)),
    FolderColorPreset("#10B981", "Emerald Mint", Color(0xFF10B981)),
    FolderColorPreset("#FF2A6D", "Neon Pink", Color(0xFFFF2A6D)),
    FolderColorPreset("#00E5FF", "Cyan Glow", Color(0xFF00E5FF)),
    FolderColorPreset("#8B5CF6", "Royal Violet", Color(0xFF8B5CF6)),
    FolderColorPreset("#F43F5E", "Rose Quartz", Color(0xFFF43F5E)),
    FolderColorPreset("#F97316", "Sunset Coral", Color(0xFFF97316)),
    FolderColorPreset("#E4E4E7", "Pure Silver", Color(0xFFE4E4E7)),
)

@HiltViewModel
class CustomizeViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = userDataRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences(),
        )

    fun setTheme(theme: ThemeConfig) {
        viewModelScope.launch {
            userDataRepository.setTheme(theme)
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

    fun setBackgroundBlurRadius(radius: Float) {
        viewModelScope.launch {
            userDataRepository.setBackgroundBlurRadius(radius)
        }
    }

    fun setCardGlassmorphism(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setCardGlassmorphism(enabled)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setDynamicColor(enabled)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            userDataRepository.setTheme(ThemeConfig.DARK)
            userDataRepository.setDynamicColor(false)
            userDataRepository.setCustomAccentColor(null)
            userDataRepository.setCustomFolderColor(null)
            userDataRepository.setCustomBackground(null, null, 0.80f)
            userDataRepository.setBackgroundBlurRadius(0f)
            userDataRepository.setCardGlassmorphism(false)
        }
    }
}

@Composable
fun CustomizeRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomizeViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    CustomizeScreen(
        preferences = prefs,
        onSetThemeMode = viewModel::setTheme,
        onSetDynamicColor = viewModel::setDynamicColor,
        onSetCustomAccentColor = viewModel::setCustomAccentColor,
        onSetCustomFolderColor = viewModel::setCustomFolderColor,
        onSetCustomBackground = viewModel::setCustomBackground,
        onSetBackgroundDimLevel = viewModel::setBackgroundDimLevel,
        onSetBackgroundBlurRadius = viewModel::setBackgroundBlurRadius,
        onSetCardGlassmorphism = viewModel::setCardGlassmorphism,
        onResetToDefaults = viewModel::resetToDefaults,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeScreen(
    preferences: UserPreferences,
    onSetThemeMode: (ThemeConfig) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomFolderColor: (String?) -> Unit,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetBackgroundBlurRadius: (Float) -> Unit,
    onSetCardGlassmorphism: (Boolean) -> Unit,
    onResetToDefaults: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appearance = preferences.appearance

    val activeAccent = appearance.customAccentColorHex
    val activeFolderColor = appearance.customFolderColorHex
    val activeBgUri = appearance.customBackgroundUri
    val activePreset = appearance.backgroundGradientPreset
    val activeDim = appearance.backgroundDimLevel
    val activeBlur = appearance.backgroundBlurRadius
    val activeGlass = appearance.cardGlassmorphism

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            // Persist image to internal files storage to avoid Android URI permission revocation
            val permanentUri = WallpaperStorageHelper.saveWallpaperImage(context, uri)
            onSetCustomBackground(permanentUri ?: uri.toString(), null, activeDim)
        }
    }

    val isDark = appearance.theme == ThemeConfig.DARK

    // Dynamic accent color computation with light mode contrast guard
    val previewAccentColor = remember(activeAccent, isDark) {
        if (activeAccent != null) {
            if (activeAccent.equals("#FFFFFF", ignoreCase = true) && !isDark) {
                Color(0xFF0F172A)
            } else {
                runCatching { Color(android.graphics.Color.parseColor(activeAccent)) }.getOrDefault(Color(0xFF3B82F6))
            }
        } else {
            Color(0xFF3B82F6)
        }
    }

    // Dynamic folder color computation
    val previewFolderColor = remember(activeFolderColor) {
        if (activeFolderColor != null) {
            runCatching { Color(android.graphics.Color.parseColor(activeFolderColor)) }.getOrDefault(Color(0xFF71717A))
        } else {
            Color(0xFF71717A)
        }
    }

    var showAccentHexDialog by remember { mutableStateOf(false) }
    var accentHexInput by remember { mutableStateOf(activeAccent ?: "#3B82F6") }

    var showFolderHexDialog by remember { mutableStateOf(false) }
    var folderHexInput by remember { mutableStateOf(activeFolderColor ?: "#71717A") }

    if (showAccentHexDialog) {
        val parsedColor = runCatching { Color(android.graphics.Color.parseColor(accentHexInput.trim())) }.getOrNull()
        AlertDialog(
            onDismissRequest = { showAccentHexDialog = false },
            shape = LumioTheme.customShapes.cardLarge,
            containerColor = LumioTheme.colors.surfaceContainerHigh,
            title = {
                Text("Custom Accent Hex", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter any 6-digit hex color (e.g. #3B82F6, #10B981, #E11D48):",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = accentHexInput,
                        onValueChange = { accentHexInput = it },
                        singleLine = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(parsedColor ?: Color.Transparent)
                                    .border(1.dp, LumioTheme.colors.outlineVariant, CircleShape),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (parsedColor == null && accentHexInput.isNotBlank()) {
                        Text(
                            "Invalid hex format. Use #RRGGBB",
                            style = LumioTheme.typography.labelSmall,
                            color = LumioTheme.colors.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = accentHexInput.trim()
                        if (parsedColor != null) {
                            val formatted = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                            onSetCustomAccentColor(formatted)
                            showAccentHexDialog = false
                        }
                    },
                    enabled = parsedColor != null,
                ) {
                    Text("Apply", color = if (parsedColor != null) previewAccentColor else LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccentHexDialog = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
        )
    }

    if (showFolderHexDialog) {
        val parsedColor = runCatching { Color(android.graphics.Color.parseColor(folderHexInput.trim())) }.getOrNull()
        AlertDialog(
            onDismissRequest = { showFolderHexDialog = false },
            shape = LumioTheme.customShapes.cardLarge,
            containerColor = LumioTheme.colors.surfaceContainerHigh,
            title = {
                Text("Custom Folder Color Hex", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter any 6-digit hex color for folder emblems (e.g. #F59E0B, #71717A):",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = folderHexInput,
                        onValueChange = { folderHexInput = it },
                        singleLine = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(parsedColor ?: Color.Transparent)
                                    .border(1.dp, LumioTheme.colors.outlineVariant, CircleShape),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (parsedColor == null && folderHexInput.isNotBlank()) {
                        Text(
                            "Invalid hex format. Use #RRGGBB",
                            style = LumioTheme.typography.labelSmall,
                            color = LumioTheme.colors.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = folderHexInput.trim()
                        if (parsedColor != null) {
                            val formatted = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                            onSetCustomFolderColor(formatted)
                            showFolderHexDialog = false
                        }
                    },
                    enabled = parsedColor != null,
                ) {
                    Text("Apply", color = if (parsedColor != null) previewAccentColor else LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFolderHexDialog = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        // Studio Top Bar
        LumioTopBar(
            title = "Lumio Studio",
            subtitle = "Theme, custom aesthetics & ambient canvas",
            onBackClick = onBackClick,
            actions = {
                TextButton(onClick = onResetToDefaults) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset",
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Reset",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            // -------------------------------------------------------------
            // 1. LIVE LUMIO APP VIEWPORT (Interactive Mockup of Lumio UI)
            // -------------------------------------------------------------
            Text(
                text = "LIVE LUMIO APP VIEWPORT",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 11.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 8.dp),
            )

            LiveLumioAppViewport(
                isDark = isDark,
                accentColor = previewAccentColor,
                folderColor = previewFolderColor,
                bgUri = activeBgUri,
                gradientPresetId = activePreset,
                dimLevel = activeDim,
                blurRadius = activeBlur,
                isGlass = activeGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // -------------------------------------------------------------
            // 2. THEME MODE (Dark / Light)
            // -------------------------------------------------------------
            Text(
                text = "THEME MODE",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 11.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LumioTheme.colors.surfaceContainerLow)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    onClick = { onSetThemeMode(ThemeConfig.DARK) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = if (isDark) previewAccentColor else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Dark Mode",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isDark) FontWeight.Bold else FontWeight.Normal),
                            color = if (isDark) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = { onSetThemeMode(ThemeConfig.LIGHT) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (!isDark) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.LightMode,
                            contentDescription = null,
                            tint = if (!isDark) previewAccentColor else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Light Mode",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = if (!isDark) FontWeight.Bold else FontWeight.Normal),
                            color = if (!isDark) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // -------------------------------------------------------------
            // 3. ACCENT COLOR
            // -------------------------------------------------------------
            Text(
                text = "ACCENT COLOR",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 11.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Custom color applied to active navigation tab, highlights, and buttons",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerLow)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dynamic Color (Material You)",
                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Syncs palette dynamically from your Android device wallpaper",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                    Switch(
                        checked = appearance.dynamicColor,
                        onCheckedChange = onSetDynamicColor,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = LumioTheme.colors.onPrimary,
                            checkedTrackColor = previewAccentColor,
                            uncheckedThumbColor = LumioTheme.colors.outlineVariant,
                            uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (!appearance.dynamicColor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AvailableAccents.forEach { preset ->
                        val effectiveHex = preset.hex
                        val isSelected = (activeAccent ?: "#3B82F6").equals(effectiveHex, ignoreCase = true)
                        val chipDisplayColor = if (effectiveHex.equals("#FFFFFF", ignoreCase = true) && !isDark) {
                            Color(0xFF0F172A)
                        } else {
                            preset.color
                        }
                        val chipDisplayName = if (effectiveHex.equals("#FFFFFF", ignoreCase = true) && !isDark) {
                            "Monochrome (Dark)"
                        } else {
                            preset.name
                        }

                        Surface(
                            onClick = { onSetCustomAccentColor(effectiveHex) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
                            border = if (isSelected) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(chipDisplayColor)
                                        .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.3f)), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = if (chipDisplayColor.luminance() > 0.5f) Color.Black else Color.White,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = chipDisplayName,
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal),
                                    color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Custom Hex Chip
                    val isCustomHexActive = activeAccent != null && AvailableAccents.none { it.hex.equals(activeAccent, ignoreCase = true) }
                    Surface(
                        onClick = {
                            accentHexInput = activeAccent ?: "#3B82F6"
                            showAccentHexDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCustomHexActive) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
                        border = if (isCustomHexActive) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.height(44.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Custom Hex",
                                tint = if (isCustomHexActive) previewAccentColor else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isCustomHexActive) activeAccent ?: "Custom" else "Custom Hex",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isCustomHexActive) FontWeight.Bold else FontWeight.Normal),
                                color = if (isCustomHexActive) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // -------------------------------------------------------------
            // 4. FOLDER COLOR
            // -------------------------------------------------------------
            Text(
                text = "FOLDER COLOR",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 11.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Styling applied to folder emblems across Files and Library screens",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AvailableFolderColors.forEach { preset ->
                    val isSelected = if (preset.hex == null) {
                        activeFolderColor == null
                    } else {
                        preset.hex.equals(activeFolderColor, ignoreCase = true)
                    }

                    Surface(
                        onClick = { onSetCustomFolderColor(preset.hex) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, previewAccentColor)
                        } else {
                            BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f))
                        },
                        modifier = Modifier.width(88.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = preset.name,
                                    tint = preset.color,
                                    modifier = Modifier.size(36.dp),
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(previewAccentColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (previewAccentColor.luminance() > 0.5f) Color.Black else Color.White,
                                            modifier = Modifier.size(10.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = preset.name,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Custom Hex Chip for Folder Color
                val isCustomFolderHexActive = activeFolderColor != null && AvailableFolderColors.none { it.hex.equals(activeFolderColor, ignoreCase = true) }
                Surface(
                    onClick = {
                        folderHexInput = activeFolderColor ?: "#71717A"
                        showFolderHexDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCustomFolderHexActive) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
                    border = if (isCustomFolderHexActive) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.width(88.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Custom Hex",
                                tint = if (isCustomFolderHexActive) previewFolderColor else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (isCustomFolderHexActive) activeFolderColor ?: "Custom" else "Custom Hex",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isCustomFolderHexActive) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (isCustomFolderHexActive) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // -------------------------------------------------------------
            // 5. BACKDROP CANVAS (Default, Ambient Gradients, Custom Photo)
            // -------------------------------------------------------------
            Text(
                text = "BACKDROP CANVAS",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 11.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Solid dark/light, ambient cinematic gradients, or custom photo wallpaper",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Default & Custom Photo options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val isDefault = activeBgUri.isNullOrBlank() && activePreset.isNullOrBlank()

                Surface(
                    onClick = {
                        onSetCustomBackground(null, null, activeDim)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerLow,
                    border = if (isDefault) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(LumioTheme.colors.background)
                                .border(1.dp, LumioTheme.colors.outlineVariant, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isDefault) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = previewAccentColor,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Solid Background",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium),
                            color = if (isDefault) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerLow,
                    border = if (!activeBgUri.isNullOrBlank()) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Custom Photo",
                            tint = if (!activeBgUri.isNullOrBlank()) previewAccentColor else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (!activeBgUri.isNullOrBlank()) "Photo Active" else "Custom Photo",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = if (!activeBgUri.isNullOrBlank()) FontWeight.Bold else FontWeight.Medium),
                            color = if (!activeBgUri.isNullOrBlank()) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Ambient Gradient Presets
            Text(
                text = "Ambient Gradients",
                style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = LumioTheme.colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LumioWallpaperPresets.presets.forEach { preset ->
                    val isSelected = activeBgUri.isNullOrBlank() &&
                        preset.id.equals(activePreset, ignoreCase = true)

                    Surface(
                        onClick = {
                            onSetCustomBackground(null, preset.id, activeDim)
                        },
                        modifier = Modifier
                            .width(108.dp)
                            .height(64.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = if (isSelected) BorderStroke(1.5.dp, previewAccentColor) else null,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(preset.colors)),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Text(
                                text = preset.name,
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.50f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(previewAccentColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (previewAccentColor.luminance() > 0.5f) Color.Black else Color.White,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // 6. SURFACE STYLING & BACKDROP CONTROLS
            // -------------------------------------------------------------
            val hasBackdropActive = !activeBgUri.isNullOrBlank() || !activePreset.isNullOrBlank()

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // Glassmorphism Card Translucency Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LumioTheme.colors.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Frosted Glass Surface",
                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Applies semi-translucent frosted glass effect to cards, bottom nav, and mini player",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                Switch(
                    checked = activeGlass,
                    onCheckedChange = { isChecked ->
                        onSetCardGlassmorphism(isChecked)
                        if (isChecked && activeBlur < 4f) {
                            onSetBackgroundBlurRadius(16f)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LumioTheme.colors.onPrimary,
                        checkedTrackColor = previewAccentColor,
                        uncheckedThumbColor = LumioTheme.colors.outlineVariant,
                        uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                    ),
                )
            }

            // Blur Slider: shown whenever Frosted Glass is active OR custom backdrop is active
            if (activeGlass || hasBackdropActive) {
                Spacer(modifier = Modifier.height(16.dp))

                val frostLabel = when {
                    activeBlur < 1f -> "Transparent Glass"
                    activeBlur < 9f -> "Subtle Frost"
                    activeBlur < 19f -> "Frosted Glass"
                    else -> "Heavy Frost"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FROST & BLUR INTENSITY",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            fontSize = 11.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                    Text(
                        text = "${activeBlur.toInt()} dp • $frostLabel",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.onSurface,
                    )
                }
                Text(
                    text = "Controls frosted diffusion on cards, bottom bar, and background surfaces",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                )
                Slider(
                    value = activeBlur,
                    onValueChange = onSetBackgroundBlurRadius,
                    valueRange = 0f..30f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewAccentColor,
                        activeTrackColor = previewAccentColor,
                        inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Wallpaper Dim Scrim (shown only when a background wallpaper or gradient is active)
            if (hasBackdropActive) {
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BACKDROP DIM CONTRAST",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            fontSize = 11.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                    Text(
                        text = "${(activeDim * 100).toInt()}%",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.onSurface,
                    )
                }
                Text(
                    text = "Controls protective contrast scrim to guarantee icon & title visibility",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                )
                Slider(
                    value = activeDim,
                    onValueChange = onSetBackgroundDimLevel,
                    valueRange = 0.20f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewAccentColor,
                        activeTrackColor = previewAccentColor,
                        inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Done Button
            Button(
                onClick = onBackClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = previewAccentColor,
                    contentColor = if (previewAccentColor.luminance() > 0.5f) Color(0xFF0F172A) else Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = "Apply & Done",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

/**
 * High-fidelity Live Lumio App Viewport displaying actual mini Lumio elements:
 * - Top Bar with search icon
 * - Folder card with selected folder color
 * - Video item with non-bold title and MX-Player style pills
 * - Mini player bar
 * - Bottom Navigation Bar with active accent color
 */
@Composable
private fun LiveLumioAppViewport(
    isDark: Boolean,
    accentColor: Color,
    folderColor: Color,
    bgUri: String?,
    gradientPresetId: String?,
    dimLevel: Float,
    blurRadius: Float,
    isGlass: Boolean,
    modifier: Modifier = Modifier,
) {
    val scrimColor = if (isDark) Color.Black else Color(0xFF1E293B)
    val cardBg = if (isGlass) {
        LumioTheme.colors.surfaceContainer.copy(alpha = 0.70f)
    } else {
        LumioTheme.colors.surfaceContainer
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) Color(0xFF0A0D14) else Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.shadow(8.dp, RoundedCornerShape(18.dp)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Wallpaper background
            if (!bgUri.isNullOrBlank()) {
                AsyncImage(
                    model = bgUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blurRadius > 0.5f) Modifier.blur(blurRadius.dp) else Modifier),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimColor.copy(alpha = dimLevel.coerceIn(0.15f, 0.95f))),
                )
            } else if (gradientPresetId != null) {
                val preset = LumioWallpaperPresets.getPreset(gradientPresetId)
                if (preset != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(preset.colors))
                            .then(if (blurRadius > 0.5f) Modifier.blur(blurRadius.dp) else Modifier),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scrimColor.copy(alpha = (dimLevel * 0.5f).coerceIn(0.1f, 0.8f))),
                    )
                }
            }

            // 2. Mockup Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Mini Top Bar
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cardBg,
                    border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accentColor),
                            )
                            Text(
                                text = "Lumio Player",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                color = LumioTheme.colors.onSurface,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = accentColor.copy(alpha = 0.20f),
                            ) {
                                Text(
                                    text = "LIVE",
                                    style = LumioTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }

                // Mini Middle Elements (Folder Card + MX Player Video Card)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Mini Folder Card with live custom folder color
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cardBg,
                        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = folderColor,
                                modifier = Modifier.size(24.dp),
                            )
                            Column {
                                Text(
                                    text = "Camera Videos",
                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "24 items",
                                    style = LumioTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Mini Video item with MX Player pill (Size & Date, normal weight title)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cardBg,
                        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Interstellar_2014.mkv",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal, fontSize = 10.sp),
                                color = LumioTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            // MX Player style pills
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(2.5.dp),
                                    color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.7f),
                                ) {
                                    Text(
                                        text = "2.4 GB",
                                        style = LumioTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Medium),
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(2.5.dp),
                                    color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.7f),
                                ) {
                                    Text(
                                        text = "14 Oct",
                                        style = LumioTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Medium),
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(2.5.dp),
                                    color = accentColor.copy(alpha = 0.25f),
                                ) {
                                    Text(
                                        text = "1080p",
                                        style = LumioTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Mini Bottom Navigation Bar with live selected Accent Color
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cardBg,
                    border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Files tab (Selected with accentColor)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Files",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                color = accentColor,
                            )
                        }

                        // Videos tab
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Movie,
                                contentDescription = null,
                                tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Videos",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }

                        // Audio tab
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Audio",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }

                        // Profile tab
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Profile",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }
    }
}
