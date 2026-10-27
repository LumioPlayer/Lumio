package org.lumio.feature.library

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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

enum class StudioTab(val title: String) {
    THEME("Theme & Colors"),
    CANVAS("Wallpapers"),
    SURFACES("Cards & Surfaces"),
}

private fun hsvToColor(hue: Float, saturation: Float = 0.9f, value: Float = 0.95f): Color {
    val hsv = floatArrayOf(hue, saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun colorToHex(color: Color): String {
    val r = (color.red * 255).toInt().coerceIn(0, 255)
    val g = (color.green * 255).toInt().coerceIn(0, 255)
    val b = (color.blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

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

    fun setPureBlackOled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setPureBlackOled(enabled)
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
            userDataRepository.setPureBlackOled(false)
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
        onSetPureBlackOled = viewModel::setPureBlackOled,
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
    onSetPureBlackOled: (Boolean) -> Unit,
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
    val haptic = LocalHapticFeedback.current
    val appearance = preferences.appearance

    val activeAccent = appearance.customAccentColorHex
    val activeFolderColor = appearance.customFolderColorHex
    val activeBgUri = appearance.customBackgroundUri
    val activePreset = appearance.backgroundGradientPreset
    val activeDim = appearance.backgroundDimLevel
    val activeBlur = appearance.backgroundBlurRadius
    val activeGlass = appearance.cardGlassmorphism
    val activePureBlackOled = appearance.pureBlackOled

    var selectedTab by remember { mutableStateOf(StudioTab.THEME) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val permanentUri = WallpaperStorageHelper.saveWallpaperImage(context, uri)
            onSetCustomBackground(permanentUri ?: uri.toString(), null, activeDim)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val isDark = appearance.theme == ThemeConfig.DARK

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

    val previewFolderColor = remember(activeFolderColor) {
        if (activeFolderColor != null) {
            runCatching { Color(android.graphics.Color.parseColor(activeFolderColor)) }.getOrDefault(Color(0xFF71717A))
        } else {
            Color(0xFF71717A)
        }
    }

    var showVisualColorPickerForAccent by remember { mutableStateOf(false) }
    var showVisualColorPickerForFolder by remember { mutableStateOf(false) }
    var showCustomGradientDialog by remember { mutableStateOf(false) }

    if (showVisualColorPickerForAccent) {
        VisualColorPickerDialog(
            title = "Pick Custom Accent Color",
            initialHex = activeAccent ?: "#3B82F6",
            onColorSelected = { hex ->
                onSetCustomAccentColor(hex)
                showVisualColorPickerForAccent = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDismiss = { showVisualColorPickerForAccent = false },
        )
    }

    if (showVisualColorPickerForFolder) {
        VisualColorPickerDialog(
            title = "Pick Custom Folder Color",
            initialHex = activeFolderColor ?: "#71717A",
            onColorSelected = { hex ->
                onSetCustomFolderColor(hex)
                showVisualColorPickerForFolder = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDismiss = { showVisualColorPickerForFolder = false },
        )
    }

    if (showCustomGradientDialog) {
        CustomGradientBuilderDialog(
            initialPresetId = activePreset,
            onGradientSelected = { presetId ->
                onSetCustomBackground(null, presetId, activeDim)
                showCustomGradientDialog = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDismiss = { showCustomGradientDialog = false },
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
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResetToDefaults()
                    },
                ) {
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
                .padding(horizontal = 16.dp),
        ) {
            // -------------------------------------------------------------
            // 1. LIVE LUMIO APP VIEWPORT (Anchored at Top)
            // -------------------------------------------------------------
            Text(
                text = "LIVE LUMIO APP VIEWPORT",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 11.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 6.dp),
            )

            LiveLumioAppViewport(
                isDark = isDark,
                pureBlackOled = activePureBlackOled,
                accentColor = previewAccentColor,
                folderColor = previewFolderColor,
                bgUri = activeBgUri,
                gradientPresetId = activePreset,
                dimLevel = activeDim,
                blurRadius = activeBlur,
                isGlass = activeGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            // -------------------------------------------------------------
            // 2. GOOGLE-STYLE SEGMENTED TABS
            // -------------------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LumioTheme.colors.surfaceContainerLow)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StudioTab.values().forEach { tab ->
                    val isTabSelected = selectedTab == tab
                    Surface(
                        onClick = {
                            if (selectedTab != tab) {
                                selectedTab = tab
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isTabSelected) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = tab.title,
                            style = LumioTheme.typography.labelMedium.copy(
                                fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp,
                            ),
                            color = if (isTabSelected) previewAccentColor else LumioTheme.colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // -------------------------------------------------------------
            // 3. TAB CONTENT (Scrollable area beneath viewport)
            // -------------------------------------------------------------
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                when (selectedTab) {
                    StudioTab.THEME -> {
                        ThemeAndColorsSection(
                            isDark = isDark,
                            pureBlackOled = activePureBlackOled,
                            dynamicColor = appearance.dynamicColor,
                            activeAccent = activeAccent,
                            previewAccentColor = previewAccentColor,
                            onSetThemeMode = { mode ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetThemeMode(mode)
                            },
                            onSetPureBlackOled = { oled ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetPureBlackOled(oled)
                            },
                            onSetDynamicColor = { dynamic ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetDynamicColor(dynamic)
                            },
                            onSelectAccent = { hex ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetCustomAccentColor(hex)
                            },
                            onOpenVisualPicker = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showVisualColorPickerForAccent = true
                            },
                        )
                    }
                    StudioTab.CANVAS -> {
                        WallpaperAndCanvasSection(
                            activeBgUri = activeBgUri,
                            activePreset = activePreset,
                            activeDim = activeDim,
                            activeBlur = activeBlur,
                            previewAccentColor = previewAccentColor,
                            onSetCustomBackground = onSetCustomBackground,
                            onSetBackgroundDimLevel = onSetBackgroundDimLevel,
                            onSetBackgroundBlurRadius = onSetBackgroundBlurRadius,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onOpenCustomGradientDialog = {
                                showCustomGradientDialog = true
                            },
                        )
                    }
                    StudioTab.SURFACES -> {
                        CardsAndFoldersSection(
                            activeFolderColor = activeFolderColor,
                            previewFolderColor = previewFolderColor,
                            activeGlass = activeGlass,
                            previewAccentColor = previewAccentColor,
                            onSetCustomFolderColor = { hex ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetCustomFolderColor(hex)
                            },
                            onSetCardGlassmorphism = { glass ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetCardGlassmorphism(glass)
                            },
                            onOpenVisualPicker = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showVisualColorPickerForFolder = true
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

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
                        .height(48.dp),
                ) {
                    Text(
                        text = "Apply & Done",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ThemeAndColorsSection(
    isDark: Boolean,
    pureBlackOled: Boolean,
    dynamicColor: Boolean,
    activeAccent: String?,
    previewAccentColor: Color,
    onSetThemeMode: (ThemeConfig) -> Unit,
    onSetPureBlackOled: (Boolean) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSelectAccent: (String?) -> Unit,
    onOpenVisualPicker: () -> Unit,
) {
    // Theme Mode Switcher
    Text(
        text = "THEME MODE",
        style = LumioTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            fontSize = 11.sp,
        ),
        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
    )
    Spacer(modifier = Modifier.height(6.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LumioTheme.colors.surfaceContainerLow)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            onClick = { onSetThemeMode(ThemeConfig.DARK) },
            shape = RoundedCornerShape(9.dp),
            color = if (isDark) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 9.dp),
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
            shape = RoundedCornerShape(9.dp),
            color = if (!isDark) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 9.dp),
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

    if (isDark) {
        Spacer(modifier = Modifier.height(10.dp))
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
                    text = "OLED Pure Black",
                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Turns dark surfaces to true #000000 for infinite contrast & battery saving",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            Switch(
                checked = pureBlackOled,
                onCheckedChange = onSetPureBlackOled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = LumioTheme.colors.onPrimary,
                    checkedTrackColor = previewAccentColor,
                    uncheckedThumbColor = LumioTheme.colors.outlineVariant,
                    uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                ),
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Dynamic Color (Material You)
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
                Text(
                    text = "Syncs palette dynamically from Android wallpaper",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            Switch(
                checked = dynamicColor,
                onCheckedChange = onSetDynamicColor,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = LumioTheme.colors.onPrimary,
                    checkedTrackColor = previewAccentColor,
                    uncheckedThumbColor = LumioTheme.colors.outlineVariant,
                    uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                ),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    }

    if (!dynamicColor) {
        Text(
            text = "ACCENT PALETTES",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                fontSize = 11.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Choose a curated palette or pick any custom visual color",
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
            // Visual Color Picker Button
            val isCustomActive = activeAccent != null && AvailableAccents.none { it.hex.equals(activeAccent, ignoreCase = true) }
            Surface(
                onClick = onOpenVisualPicker,
                shape = RoundedCornerShape(12.dp),
                color = if (isCustomActive) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
                border = if (isCustomActive) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.height(44.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = "Color Picker",
                        tint = if (isCustomActive) previewAccentColor else LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (isCustomActive) activeAccent ?: "Custom" else "Color Picker",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.Normal),
                        color = if (isCustomActive) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                    )
                }
            }

            AvailableAccents.forEach { preset ->
                val isSelected = (activeAccent ?: "#3B82F6").equals(preset.hex, ignoreCase = true)
                val chipDisplayColor = if (preset.hex.equals("#FFFFFF", ignoreCase = true) && !isDark) {
                    Color(0xFF0F172A)
                } else {
                    preset.color
                }
                val chipDisplayName = if (preset.hex.equals("#FFFFFF", ignoreCase = true) && !isDark) {
                    "Monochrome"
                } else {
                    preset.name
                }

                Surface(
                    onClick = { onSelectAccent(preset.hex) },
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
        }
    }
}

@Composable
private fun WallpaperAndCanvasSection(
    activeBgUri: String?,
    activePreset: String?,
    activeDim: Float,
    activeBlur: Float,
    previewAccentColor: Color,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetBackgroundBlurRadius: (Float) -> Unit,
    onPickPhoto: () -> Unit,
    onOpenCustomGradientDialog: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val hasBackdropActive = !activeBgUri.isNullOrBlank() || !activePreset.isNullOrBlank()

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
        text = "Clean solid, ambient cinematic gradients, or custom photo wallpaper",
        style = LumioTheme.typography.bodySmall,
        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
    )
    Spacer(modifier = Modifier.height(10.dp))

    // Solid vs Custom Photo
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val isDefault = activeBgUri.isNullOrBlank() && activePreset.isNullOrBlank()

        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onPickPhoto()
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

    Spacer(modifier = Modifier.height(14.dp))

    // Ambient Gradients + Custom Gradient Builder
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Ambient Gradients",
            style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = LumioTheme.colors.onSurfaceVariant,
        )
        TextButton(onClick = onOpenCustomGradientDialog) {
            Icon(Icons.Default.Gradient, contentDescription = null, modifier = Modifier.size(14.dp), tint = previewAccentColor)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Create Gradient", style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = previewAccentColor)
        }
    }
    Spacer(modifier = Modifier.height(6.dp))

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
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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

    if (hasBackdropActive) {
        Spacer(modifier = Modifier.height(16.dp))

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
            text = "Protective contrast scrim guaranteeing icon & title visibility",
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

        Spacer(modifier = Modifier.height(14.dp))

        val blurLabel = when {
            activeBlur < 1f -> "Sharp / No Blur"
            activeBlur < 9f -> "Subtle Soft Focus"
            activeBlur < 19f -> "Ambient Bokeh"
            else -> "Deep Cinematic Blur"
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "WALLPAPER BLUR DIFFUSION",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 11.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Text(
                text = "${activeBlur.toInt()} dp • $blurLabel",
                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurface,
            )
        }
        Text(
            text = "Diffuses photo wallpaper or gradient presets into smooth ambient backdrops",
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
    } else {
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LumioTheme.colors.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Select a photo wallpaper or gradient preset above to adjust ambient blur and contrast dimming.",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CardsAndFoldersSection(
    activeFolderColor: String?,
    previewFolderColor: Color,
    activeGlass: Boolean,
    previewAccentColor: Color,
    onSetCustomFolderColor: (String?) -> Unit,
    onSetCardGlassmorphism: (Boolean) -> Unit,
    onOpenVisualPicker: () -> Unit,
) {
    Text(
        text = "FOLDER EMBLEMS",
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
        // Visual Color Picker for Folder
        val isCustomFolderActive = activeFolderColor != null && AvailableFolderColors.none { it.hex.equals(activeFolderColor, ignoreCase = true) }
        Surface(
            onClick = onOpenVisualPicker,
            shape = RoundedCornerShape(12.dp),
            color = if (isCustomFolderActive) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
            border = if (isCustomFolderActive) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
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
                        contentDescription = "Custom Color",
                        tint = if (isCustomFolderActive) previewFolderColor else LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = if (isCustomFolderActive) activeFolderColor ?: "Custom" else "Color Picker",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isCustomFolderActive) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (isCustomFolderActive) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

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
                border = if (isSelected) BorderStroke(1.5.dp, previewAccentColor) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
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
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Translucent Cards Switch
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
                text = "Translucent Cards & Outlines",
                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Subtle surface transparency and hairline borders so your ambient wallpaper shines through",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
        Switch(
            checked = activeGlass,
            onCheckedChange = onSetCardGlassmorphism,
            colors = SwitchDefaults.colors(
                checkedThumbColor = LumioTheme.colors.onPrimary,
                checkedTrackColor = previewAccentColor,
                uncheckedThumbColor = LumioTheme.colors.outlineVariant,
                uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
            ),
        )
    }
}

/**
 * Visual Color Picker Dialog providing Hue Rainbow Slider + Saturation/Lightness Slider
 * with live real-time swatch preview and quick palette dots.
 */
@Composable
fun VisualColorPickerDialog(
    title: String,
    initialHex: String?,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var hue by remember {
        val initialColor = runCatching { Color(android.graphics.Color.parseColor(initialHex ?: "#3B82F6")) }.getOrDefault(Color(0xFF3B82F6))
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(android.graphics.Color.rgb((initialColor.red * 255).toInt(), (initialColor.green * 255).toInt(), (initialColor.blue * 255).toInt()), hsv)
        mutableFloatStateOf(hsv[0])
    }
    var saturation by remember { mutableFloatStateOf(0.9f) }
    var lightness by remember { mutableFloatStateOf(0.95f) }

    val currentColor = remember(hue, saturation, lightness) {
        hsvToColor(hue, saturation, lightness)
    }
    val currentHex = remember(currentColor) {
        colorToHex(currentColor)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LumioTheme.customShapes.cardLarge,
        containerColor = LumioTheme.colors.surfaceContainerHigh,
        title = {
            Text(title, style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Live Swatch Preview & Hex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerLow)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(currentColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    )
                    Column {
                        Text(
                            text = currentHex,
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "Live Color Preview",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                // Hue Rainbow Slider
                Text(
                    text = "Color Hue",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red,
                                ),
                            ),
                        ),
                )
                Slider(
                    value = hue,
                    onValueChange = { hue = it },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = currentColor,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Lightness & Saturation Slider
                Text(
                    text = "Lightness / Vibrance",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurfaceVariant,
                )
                Slider(
                    value = lightness,
                    onValueChange = { lightness = it },
                    valueRange = 0.35f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = currentColor,
                        activeTrackColor = currentColor,
                        inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onColorSelected(currentHex) },
                colors = ButtonDefaults.buttonColors(containerColor = currentColor),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    "Apply Color",
                    color = if (currentColor.luminance() > 0.5f) Color.Black else Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
            }
        },
    )
}

/**
 * Custom Gradient Builder Dialog: allows user to visually blend two colors
 * and see the resulting gradient in real time.
 */
@Composable
fun CustomGradientBuilderDialog(
    initialPresetId: String?,
    onGradientSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var color1Hue by remember { mutableFloatStateOf(260f) }
    var color2Hue by remember { mutableFloatStateOf(340f) }

    val color1 = remember(color1Hue) { hsvToColor(color1Hue, 0.9f, 0.25f) }
    val color2 = remember(color2Hue) { hsvToColor(color2Hue, 0.9f, 0.15f) }

    val hex1 = remember(color1) { colorToHex(color1) }
    val hex2 = remember(color2) { colorToHex(color2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LumioTheme.customShapes.cardLarge,
        containerColor = LumioTheme.colors.surfaceContainerHigh,
        title = {
            Text("Create Custom Gradient", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Live Gradient Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(color1, color2, Color.Black)))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$hex1  →  $hex2",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }

                Text("Top Shade", style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = LumioTheme.colors.onSurfaceVariant)
                Slider(
                    value = color1Hue,
                    onValueChange = { color1Hue = it },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = color1, activeTrackColor = color1),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Bottom Shade", style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = LumioTheme.colors.onSurfaceVariant)
                Slider(
                    value = color2Hue,
                    onValueChange = { color2Hue = it },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = color2, activeTrackColor = color2),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onGradientSelected("CUSTOM:$hex1,$hex2") },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Apply Gradient", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
            }
        },
    )
}

/**
 * High-fidelity Live Lumio App Viewport displaying actual mini Lumio elements:
 * - Top Bar with search icon
 * - Folder card with selected folder color
 * - Video item with non-bold title and MX-Player style pills
 * - Mini player bar with frosted glass specular border
 * - Bottom Navigation Bar with active accent color
 */
@Composable
private fun LiveLumioAppViewport(
    isDark: Boolean,
    pureBlackOled: Boolean = false,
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
    val glassBorder = if (isGlass) BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)) else BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f))

    val viewportSurfaceColor = when {
        isDark && pureBlackOled -> Color.Black
        isDark -> Color(0xFF0A0D14)
        else -> Color(0xFFF1F5F9)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = viewportSurfaceColor,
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
                    border = glassBorder,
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

                // Mini Middle Elements (Folder Card + Video Card)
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
                        border = glassBorder,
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

                    // Mini Video item with MX Player pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cardBg,
                        border = glassBorder,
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

                // Mini Bottom Navigation Bar with live selected Accent Color & Glass specular border
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cardBg,
                    border = glassBorder,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
