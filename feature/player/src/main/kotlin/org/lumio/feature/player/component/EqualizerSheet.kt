package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.platform.audio.EqualizerState
import org.lumio.feature.player.util.rememberArtworkPalette

@Composable
fun EqualizerSheet(
    equalizerState: EqualizerState,
    onToggleEnabled: (Boolean) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onLoudnessGainChange: (Int) -> Unit = {},
    onBassBoostChange: (Int) -> Unit = {},
    onVirtualizerChange: (Int) -> Unit = {},
    onToggleDialogueClarity: (Boolean) -> Unit = {},
    onToggleVolumeLeveling: (Boolean) -> Unit = {},
    mediaItem: MediaItem? = null,
    modifier: Modifier = Modifier,
) {
    val activePalette = rememberArtworkPalette(mediaItem?.let { it.uri.ifBlank { it.path } })
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val effectiveMaxHeight = (screenHeightDp * 0.90f).dp

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        maxHeight = effectiveMaxHeight,
        dragHandle = null,
        containerColor = LumioTheme.colors.surfaceContainerLowest,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .background(
                    Brush.verticalGradient(
                        0.0f to activePalette.dominantColor.copy(alpha = 0.25f),
                        0.30f to activePalette.dominantColor.copy(alpha = 0.08f),
                        0.65f to Color.Transparent,
                        1.0f to Color.Transparent,
                    ),
                ),
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LumioTheme.spacing.marginMobile)
                .padding(top = 16.dp, bottom = 28.dp),
        ) {
            // Header: Title + Active Status + Reset & Power Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LumioTheme.colors.primary.copy(alpha = 0.15f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Audio Equalizer",
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = if (equalizerState.isEnabled) "Real-time audio processing" else "Bypassed",
                            style = LumioTheme.typography.labelSmall,
                            color = if (equalizerState.isEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (equalizerState.isEnabled && equalizerState.isAvailable) {
                        TextButton(
                            onClick = onReset,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset",
                                modifier = Modifier.size(16.dp),
                                tint = LumioTheme.colors.primary,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reset",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.primary,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Switch(
                        checked = equalizerState.isEnabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = LumioTheme.colors.onPrimary,
                            checkedTrackColor = LumioTheme.colors.primary,
                            uncheckedThumbColor = LumioTheme.colors.outline,
                            uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!equalizerState.isAvailable) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                ) {
                    Text(
                        text = "Equalizer is active during media playback. Start playing audio to adjust frequency bands and audio enhancements.",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                // Presets Carousel
                if (equalizerState.presets.isNotEmpty()) {
                    Text(
                        text = "PRESETS",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item {
                            val isCustom = equalizerState.currentPresetIndex == -1
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isCustom) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHigh,
                                border = if (isCustom) null else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { /* Already custom */ },
                            ) {
                                Text(
                                    text = "Custom",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = if (isCustom) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isCustom) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                )
                            }
                        }

                        itemsIndexed(equalizerState.presets) { index, presetName ->
                            val isSelected = equalizerState.currentPresetIndex == index
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHigh,
                                border = if (isSelected) null else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onSelectPreset(index) },
                            ) {
                                Text(
                                    text = presetName,
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 1. Graphic Equalizer Frequency Bands
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "FREQUENCY BANDS",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                ),
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                            Text(
                                text = "±15 dB Range",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        equalizerState.bands.forEach { band ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = band.formattedFreq,
                                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = LumioTheme.colors.onSurface,
                                    modifier = Modifier.width(62.dp),
                                )

                                LumioThinSlider(
                                    value = band.levelMb.toFloat(),
                                    onValueChange = { newVal ->
                                        onBandLevelChange(band.index, newVal.toInt())
                                    },
                                    valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                                    enabled = equalizerState.isEnabled,
                                    modifier = Modifier.weight(1f),
                                )

                                Text(
                                    text = band.formattedGain,
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.End,
                                    ),
                                    color = if (band.levelMb != 0 && equalizerState.isEnabled) {
                                        LumioTheme.colors.primary
                                    } else {
                                        LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f)
                                    },
                                    modifier = Modifier.width(52.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Audio Enhancements Card
                Text(
                    text = "AUDIO ENHANCEMENTS",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Bass Boost Slider
                        EqualizerSliderRow(
                            icon = Icons.Default.GraphicEq,
                            title = "Bass Boost",
                            valueText = if (equalizerState.bassBoostStrength == 0) "Off" else "${equalizerState.bassBoostStrength / 10}%",
                            isActive = equalizerState.bassBoostStrength > 0 && equalizerState.isEnabled,
                            sliderValue = equalizerState.bassBoostStrength.toFloat(),
                            valueRange = 0f..1000f,
                            enabled = equalizerState.isEnabled,
                            onValueChange = { onBassBoostChange(it.toInt()) },
                        )

                        // 3D Surround Virtualizer Slider
                        EqualizerSliderRow(
                            icon = Icons.Default.Headphones,
                            title = "3D Surround Virtualizer",
                            valueText = if (equalizerState.virtualizerStrength == 0) "Off" else "${equalizerState.virtualizerStrength / 10}%",
                            isActive = equalizerState.virtualizerStrength > 0 && equalizerState.isEnabled,
                            sliderValue = equalizerState.virtualizerStrength.toFloat(),
                            valueRange = 0f..1000f,
                            enabled = equalizerState.isEnabled,
                            onValueChange = { onVirtualizerChange(it.toInt()) },
                        )

                        // Audio Boost (Loudness) Slider
                        val gainDb = equalizerState.loudnessGainMb / 100
                        val percent = (equalizerState.loudnessGainMb / 1200f * 100).toInt()
                        EqualizerSliderRow(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            title = "Audio Boost (Loudness)",
                            valueText = if (equalizerState.loudnessGainMb == 0) "Off" else "+${gainDb} dB ($percent%)",
                            isActive = equalizerState.loudnessGainMb > 0 && equalizerState.isEnabled,
                            sliderValue = equalizerState.loudnessGainMb.toFloat(),
                            valueRange = 0f..1200f,
                            enabled = equalizerState.isEnabled,
                            onValueChange = { onLoudnessGainChange(it.toInt()) },
                        )

                        androidx.compose.material3.HorizontalDivider(
                            color = LumioTheme.colors.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 2.dp),
                        )

                        // Dialogue Clarity Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Speech Clarity",
                                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Text(
                                    text = "Enhances vocal frequencies and softens harsh effects",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                                )
                            }
                            Switch(
                                checked = equalizerState.isDialogueClarityEnabled,
                                onCheckedChange = onToggleDialogueClarity,
                                enabled = equalizerState.isEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = LumioTheme.colors.onPrimary,
                                    checkedTrackColor = LumioTheme.colors.primary,
                                    uncheckedThumbColor = LumioTheme.colors.outline,
                                    uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                                ),
                            )
                        }

                        // Intelligent Volume Leveling Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Intelligent Volume Leveling",
                                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Text(
                                    text = "Normalizes loud spikes for smooth night listening",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                                )
                            }
                            Switch(
                                checked = equalizerState.isVolumeLevelingEnabled,
                                onCheckedChange = onToggleVolumeLeveling,
                                enabled = equalizerState.isEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = LumioTheme.colors.onPrimary,
                                    checkedTrackColor = LumioTheme.colors.primary,
                                    uncheckedThumbColor = LumioTheme.colors.outline,
                                    uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                                ),
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun EqualizerSliderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    valueText: String,
    isActive: Boolean,
    sliderValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = LumioTheme.colors.onSurface,
                )
            }
            Text(
                text = valueText,
                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = sliderValue,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = LumioTheme.colors.primary,
                activeTrackColor = LumioTheme.colors.primary,
                inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
            ),
            modifier = Modifier.fillMaxWidth().height(26.dp),
        )
    }
}
