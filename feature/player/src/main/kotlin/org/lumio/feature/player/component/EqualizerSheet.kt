package org.lumio.feature.player.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WifiOff
import org.lumio.feature.player.model.SubtitleBackground
import org.lumio.feature.player.model.SubtitleColor
import org.lumio.feature.player.model.SubtitleEdgeType
import org.lumio.feature.player.model.SubtitleHorizontalAlignment
import org.lumio.feature.player.model.SubtitleVerticalPlacement
import org.lumio.feature.player.util.rememberArtworkPalette
import org.lumio.media.playback.api.TracksState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.common.util.TimeFormatter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.TrackInfo
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode


@Composable
fun EqualizerSheet(
    equalizerState: org.lumio.core.platform.audio.EqualizerState,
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
) {
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            // Header: Title + Real-time Power Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Audio Equalizer",
                            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = if (equalizerState.isEnabled) "Real-time processing active" else "Processing bypassed",
                            style = LumioTheme.typography.labelSmall,
                            color = if (equalizerState.isEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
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

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            if (!equalizerState.isAvailable) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                ) {
                    Text(
                        text = "Equalizer is active during media playback. Start playing audio to adjust frequency bands.",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                // Audio Boost (Loudness Enhancer up to +20 dB)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHigh)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (equalizerState.loudnessGainMb > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Audio Boost (Loudness)",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                        val gainDb = equalizerState.loudnessGainMb / 100
                        val percent = (equalizerState.loudnessGainMb / 1200f * 100).toInt()
                        Text(
                            text = if (equalizerState.loudnessGainMb == 0) "Off" else "+${gainDb} dB ($percent%)",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (equalizerState.loudnessGainMb > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = equalizerState.loudnessGainMb.toFloat(),
                        onValueChange = { onLoudnessGainChange(it.toInt()) },
                        valueRange = 0f..1200f,
                        enabled = equalizerState.isEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                            inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Bass Boost
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHigh)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (equalizerState.bassBoostStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bass Boost",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                        val percent = equalizerState.bassBoostStrength / 10
                        Text(
                            text = if (equalizerState.bassBoostStrength == 0) "Off" else "$percent%",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (equalizerState.bassBoostStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = equalizerState.bassBoostStrength.toFloat(),
                        onValueChange = { onBassBoostChange(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = equalizerState.isEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                            inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // 3D Audio Virtualizer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHigh)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = null,
                                tint = if (equalizerState.virtualizerStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "3D Surround Virtualizer",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                        val percent = equalizerState.virtualizerStrength / 10
                        Text(
                            text = if (equalizerState.virtualizerStrength == 0) "Off" else "$percent%",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (equalizerState.virtualizerStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = equalizerState.virtualizerStrength.toFloat(),
                        onValueChange = { onVirtualizerChange(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = equalizerState.isEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                            inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Speech & Dialogue Clarity (Night Mode)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Speech Clarity (Night Mode)",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Boosts vocal clarity while softening loud explosions",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        Switch(
                            checked = equalizerState.isDialogueClarityEnabled,
                            onCheckedChange = onToggleDialogueClarity,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LumioTheme.colors.onPrimary,
                                checkedTrackColor = LumioTheme.colors.primary,
                                uncheckedThumbColor = LumioTheme.colors.outline,
                                uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Intelligent Volume Leveling (Night Mode Normalizer)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Intelligent Volume Leveling",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Auto-normalizes track volume to prevent loud audio spikes",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        Switch(
                            checked = equalizerState.isVolumeLevelingEnabled,
                            onCheckedChange = onToggleVolumeLeveling,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LumioTheme.colors.onPrimary,
                                checkedTrackColor = LumioTheme.colors.primary,
                                uncheckedThumbColor = LumioTheme.colors.outline,
                                uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

                // Presets Carousel
                if (equalizerState.presets.isNotEmpty()) {
                    Text(
                        text = "PRESETS",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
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
                                shape = RoundedCornerShape(16.dp),
                                color = if (isCustom) LumioTheme.colors.primaryContainer else LumioTheme.colors.surfaceContainerHigh,
                                border = if (isCustom) BorderStroke(1.dp, LumioTheme.colors.primary) else null,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { /* Already custom */ },
                            ) {
                                Text(
                                    text = "Custom",
                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isCustom) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }

                        itemsIndexed(equalizerState.presets) { index, presetName ->
                            val isSelected = equalizerState.currentPresetIndex == index
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) LumioTheme.colors.primaryContainer else LumioTheme.colors.surfaceContainerHigh,
                                border = if (isSelected) BorderStroke(1.dp, LumioTheme.colors.primary) else null,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectPreset(index) },
                            ) {
                                Text(
                                    text = presetName,
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
                }

                // Frequency Bands Slider List (Mobile friendly, ergonomic, non-conflicting touch targets)
                Text(
                    text = "FREQUENCY BANDS",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(equalizerState.bands, key = { it.index }) { band ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = band.formattedFreq,
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                                modifier = Modifier.width(64.dp),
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
                                color = if (band.levelMb != 0 && equalizerState.isEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.width(52.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Reset Action
                Button(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                        contentColor = LumioTheme.colors.primary,
                    ),
                ) {
                    Text(text = "Reset to Flat (0 dB)")
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}
