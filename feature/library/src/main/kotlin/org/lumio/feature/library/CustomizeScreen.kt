package org.lumio.feature.library

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.AppThemePreset
import org.lumio.core.designsystem.theme.AppThemePresets
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.getAppThemePreset
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository
import org.lumio.feature.library.component.LiveThemePreviewCard
import javax.inject.Inject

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
        viewModelScope.launch { userDataRepository.setTheme(theme) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { userDataRepository.setDynamicColor(enabled) }
    }

    fun setPureBlackOled(enabled: Boolean) {
        viewModelScope.launch { userDataRepository.setPureBlackOled(enabled) }
    }

    fun selectThemePreset(preset: AppThemePreset) {
        viewModelScope.launch {
            userDataRepository.setDynamicColor(false)
            userDataRepository.setThemePreset(preset.id)
            userDataRepository.setCustomAccentColor(preset.primaryHex)
            userDataRepository.setCustomFolderColor(preset.folderHex)
        }
    }

    fun setFolderTint(useMatchingAccent: Boolean, activePreset: AppThemePreset) {
        viewModelScope.launch {
            val hex = if (useMatchingAccent) activePreset.folderHex else "#64748B"
            userDataRepository.setCustomFolderColor(hex)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            userDataRepository.setTheme(ThemeConfig.SYSTEM)
            userDataRepository.setDynamicColor(false)
            userDataRepository.setPureBlackOled(false)
            userDataRepository.setThemePreset("default")
            userDataRepository.setCustomAccentColor(null)
            userDataRepository.setCustomFolderColor(null)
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
        onSetTheme = viewModel::setTheme,
        onSetDynamicColor = viewModel::setDynamicColor,
        onSetPureBlackOled = viewModel::setPureBlackOled,
        onSelectPreset = viewModel::selectThemePreset,
        onSetFolderTint = viewModel::setFolderTint,
        onResetToDefaults = viewModel::resetToDefaults,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeScreen(
    preferences: UserPreferences,
    onSetTheme: (ThemeConfig) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetPureBlackOled: (Boolean) -> Unit,
    onSelectPreset: (AppThemePreset) -> Unit,
    onSetFolderTint: (useMatchingAccent: Boolean, activePreset: AppThemePreset) -> Unit,
    onResetToDefaults: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val isExpanded = configuration.screenWidthDp >= 600 || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (preferences.appearance.theme) {
        ThemeConfig.SYSTEM -> isSystemDark
        ThemeConfig.DARK -> true
        ThemeConfig.LIGHT -> false
    }

    val activePreset = remember(preferences.appearance.themePreset) {
        getAppThemePreset(preferences.appearance.themePreset)
    }

    val activeAccentColor = if (preferences.appearance.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MaterialTheme.colorScheme.primary
    } else {
        preferences.appearance.customAccentColorHex?.let {
            runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
        } ?: activePreset.primary
    }

    val activeFolderColor = preferences.appearance.customFolderColorHex?.let {
        runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
    } ?: activePreset.folderColor

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        LumioTopBar(
            title = "Theme Customizer",
            subtitle = "Palettes, aesthetics & dark modes",
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = onResetToDefaults) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset to defaults",
                        tint = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            },
        )

        if (isExpanded) {
            // Adaptive 2-Pane: Pinned Live Preview (Left 40%), Scrollable Controls (Right 60%)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Left 40% Pinned
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "Live Preview",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.onSurface,
                    )
                    LiveThemePreviewCard(
                        accentColor = activeAccentColor,
                        folderColor = activeFolderColor,
                        isDark = isDark,
                        isPureBlack = preferences.appearance.pureBlackOled && isDark,
                        isDynamicColor = preferences.appearance.dynamicColor,
                    )
                    Text(
                        text = "Real-time preview of controls, badges, scrubbing, and folders in your chosen aesthetic.",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }

                // Right 60% Controls
                Box(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        ThemeControlsSection(
                            preferences = preferences,
                            activePreset = activePreset,
                            onSetTheme = onSetTheme,
                            onSetDynamicColor = onSetDynamicColor,
                            onSetPureBlackOled = onSetPureBlackOled,
                            onSelectPreset = onSelectPreset,
                            onSetFolderTint = onSetFolderTint,
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        } else {
            // Compact: Single vertical scroll
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                LiveThemePreviewCard(
                    accentColor = activeAccentColor,
                    folderColor = activeFolderColor,
                    isDark = isDark,
                    isPureBlack = preferences.appearance.pureBlackOled && isDark,
                    isDynamicColor = preferences.appearance.dynamicColor,
                )

                ThemeControlsSection(
                    preferences = preferences,
                    activePreset = activePreset,
                    onSetTheme = onSetTheme,
                    onSetDynamicColor = onSetDynamicColor,
                    onSetPureBlackOled = onSetPureBlackOled,
                    onSelectPreset = onSelectPreset,
                    onSetFolderTint = onSetFolderTint,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeControlsSection(
    preferences: UserPreferences,
    activePreset: AppThemePreset,
    onSetTheme: (ThemeConfig) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetPureBlackOled: (Boolean) -> Unit,
    onSelectPreset: (AppThemePreset) -> Unit,
    onSetFolderTint: (useMatchingAccent: Boolean, activePreset: AppThemePreset) -> Unit,
) {
    // 1. Appearance Mode
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Appearance Mode",
            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = LumioTheme.colors.onSurface,
        )

        val themeModes = listOf(
            ThemeConfig.SYSTEM to "System",
            ThemeConfig.LIGHT to "Light",
            ThemeConfig.DARK to "Dark",
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            themeModes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = preferences.appearance.theme == mode,
                    onClick = { onSetTheme(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = themeModes.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = LumioTheme.colors.primary,
                        activeContentColor = LumioTheme.colors.onPrimary,
                        inactiveContainerColor = LumioTheme.colors.surfaceContainerHigh,
                        inactiveContentColor = LumioTheme.colors.onSurface,
                    ),
                ) {
                    Text(label, style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }

        // Pure Black OLED Toggle (Hidden if light mode is selected)
        AnimatedVisibility(
            visible = preferences.appearance.theme != ThemeConfig.LIGHT,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumioTheme.colors.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetPureBlackOled(!preferences.appearance.pureBlackOled) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pure Black (AMOLED)",
                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "True #000000 pixels for infinite contrast and battery savings",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.appearance.pureBlackOled,
                        onCheckedChange = onSetPureBlackOled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = LumioTheme.colors.onPrimary,
                            checkedTrackColor = LumioTheme.colors.primary,
                        ),
                    )
                }
            }
        }
    }

    // 2. Dynamic Color (Android 12+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "System Wallpaper Colors",
                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurface,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumioTheme.colors.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetDynamicColor(!preferences.appearance.dynamicColor) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            text = "Automatically extract palette from Android device wallpaper",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.appearance.dynamicColor,
                        onCheckedChange = onSetDynamicColor,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = LumioTheme.colors.onPrimary,
                            checkedTrackColor = LumioTheme.colors.primary,
                        ),
                    )
                }
            }
        }
    }

    // 3. Curated Presets
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Curated Presets",
                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurface,
            )

            if (preferences.appearance.dynamicColor) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = LumioTheme.colors.primary.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "Driven by Android Wallpaper",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        val gridAlpha = if (preferences.appearance.dynamicColor) 0.45f else 1.0f

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(gridAlpha),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppThemePresets.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowPresets.forEach { preset ->
                        val isSelected = !preferences.appearance.dynamicColor &&
                            (preferences.appearance.themePreset == preset.id ||
                                (preferences.appearance.themePreset == null && preset.id == "default"))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) LumioTheme.colors.primaryContainer.copy(alpha = 0.22f) else LumioTheme.colors.surfaceContainer,
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.20f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectPreset(preset) },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    // Tri-tone color bubbles
                                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(preset.primary, CircleShape),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(preset.secondary, CircleShape),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(preset.tertiary, CircleShape),
                                        )
                                    }

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(LumioTheme.colors.primary, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = LumioTheme.colors.onPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }

                                Column {
                                    Text(
                                        text = preset.name,
                                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = preset.description,
                                        style = LumioTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    if (rowPresets.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // 4. Folder Tint
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Folder Color Tint",
            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = LumioTheme.colors.onSurface,
        )

        val isMatchingAccent = preferences.appearance.customFolderColorHex == null ||
            preferences.appearance.customFolderColorHex.equals(activePreset.folderHex, ignoreCase = true)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isMatchingAccent) LumioTheme.colors.primaryContainer.copy(alpha = 0.22f) else LumioTheme.colors.surfaceContainer,
                border = BorderStroke(
                    1.5.dp,
                    if (isMatchingAccent) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.20f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSetFolderTint(true, activePreset) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(activePreset.folderColor, CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Match Theme Accent",
                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "Harmonious tint with active preset",
                            style = LumioTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (!isMatchingAccent) LumioTheme.colors.primaryContainer.copy(alpha = 0.22f) else LumioTheme.colors.surfaceContainer,
                border = BorderStroke(
                    1.5.dp,
                    if (!isMatchingAccent) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.20f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSetFolderTint(false, activePreset) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(Color(0xFF64748B), CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Neutral Slate",
                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "Subtle distraction-free neutral",
                            style = LumioTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
