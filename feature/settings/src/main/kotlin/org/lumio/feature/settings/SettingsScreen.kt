package org.lumio.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()

    SettingsScreen(
        theme = prefs.appearance.theme,
        dynamicColor = prefs.appearance.dynamicColor,
        decoderPriority = prefs.advanced.decoderPriority,
        debugOverlay = prefs.advanced.debugOverlayEnabled,
        onThemeChange = viewModel::setTheme,
        onDynamicColorChange = viewModel::setDynamicColor,
        onDecoderPriorityChange = viewModel::setDecoderPriority,
        onDebugOverlayChange = viewModel::setDebugOverlayEnabled,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    theme: ThemeConfig,
    dynamicColor: Boolean,
    decoderPriority: DecoderPriority,
    debugOverlay: Boolean,
    onThemeChange: (ThemeConfig) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onDecoderPriorityChange: (DecoderPriority) -> Unit,
    onDebugOverlayChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(title = "Settings")

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = LumioTheme.spacing.marginMobile),
            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
        ) {
            // Appearance Section
            item {
                SettingsSectionHeader(title = "Appearance")
                SettingsClickableItem(
                    title = "Theme",
                    subtitle = when (theme) {
                        ThemeConfig.SYSTEM -> "System Default"
                        ThemeConfig.DARK -> "Cinematic Dark"
                        ThemeConfig.BLACK -> "OLED True Black"
                        ThemeConfig.LIGHT -> "Light Canvas"
                    },
                    onClick = {
                        val next = when (theme) {
                            ThemeConfig.DARK -> ThemeConfig.BLACK
                            ThemeConfig.BLACK -> ThemeConfig.LIGHT
                            ThemeConfig.LIGHT -> ThemeConfig.SYSTEM
                            ThemeConfig.SYSTEM -> ThemeConfig.DARK
                        }
                        onThemeChange(next)
                    },
                )

                SettingsSwitchItem(
                    title = "Dynamic Wallpaper Color",
                    subtitle = "Accent UI using Android 12+ Material You wallpaper colors",
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // Playback & Gestures Section
            item {
                SettingsSectionHeader(title = "Playback & Gestures")
                SettingsClickableItem(
                    title = "Double-tap to Seek",
                    subtitle = "10 seconds",
                    onClick = {},
                )
                SettingsClickableItem(
                    title = "Volume & Brightness Gestures",
                    subtitle = "Vertical swipe on left/right screen edges",
                    onClick = {},
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // Decoder & Engine Section
            item {
                SettingsSectionHeader(title = "Decoder & Hardware")
                SettingsClickableItem(
                    title = "Decoder Priority",
                    subtitle = when (decoderPriority) {
                        DecoderPriority.AUTO -> "Auto (Prefer Hardware MediaCodec)"
                        DecoderPriority.FORCE_HARDWARE -> "Force Hardware Only"
                        DecoderPriority.FORCE_SOFTWARE -> "Force Software Decoders"
                    },
                    onClick = {
                        val next = when (decoderPriority) {
                            DecoderPriority.AUTO -> DecoderPriority.FORCE_HARDWARE
                            DecoderPriority.FORCE_HARDWARE -> DecoderPriority.FORCE_SOFTWARE
                            DecoderPriority.FORCE_SOFTWARE -> DecoderPriority.AUTO
                        }
                        onDecoderPriorityChange(next)
                    },
                )

                SettingsSwitchItem(
                    title = "Technical Debug Overlay",
                    subtitle = "Display live decoder, dropped frames, bitrate HUD during playback",
                    checked = debugOverlay,
                    onCheckedChange = onDebugOverlayChange,
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // Privacy & About Section
            item {
                SettingsSectionHeader(title = "Privacy & Transparency")
                SettingsClickableItem(
                    title = "Zero Telemetry Policy",
                    subtitle = "Lumio never collects data, analytics, or user identifiers.",
                    onClick = {},
                )
                SettingsClickableItem(
                    title = "Open Source Licenses",
                    subtitle = "Apache 2.0 • Media3 • Jetpack Compose",
                    onClick = {},
                )
                SettingsClickableItem(
                    title = "Version",
                    subtitle = "Lumio 1.0.0 (Production Build)",
                    onClick = {},
                )
                Spacer(modifier = Modifier.height(LumioTheme.spacing.space32))
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = LumioTheme.colors.primary,
        modifier = Modifier.padding(vertical = LumioTheme.spacing.space8),
    )
}

@Composable
private fun SettingsClickableItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = LumioTheme.spacing.space8),
    ) {
        Text(
            text = title,
            style = LumioTheme.typography.bodyLarge,
            color = LumioTheme.colors.onSurface,
        )
        Text(
            text = subtitle,
            style = LumioTheme.typography.bodyMedium,
            color = LumioTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = LumioTheme.spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = LumioTheme.typography.bodyLarge,
                color = LumioTheme.colors.onSurface,
            )
            Text(
                text = subtitle,
                style = LumioTheme.typography.bodyMedium,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = LumioTheme.colors.onPrimaryContainer,
                checkedTrackColor = LumioTheme.colors.primaryContainer,
                uncheckedThumbColor = LumioTheme.colors.outline,
                uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
            ),
        )
    }
}
