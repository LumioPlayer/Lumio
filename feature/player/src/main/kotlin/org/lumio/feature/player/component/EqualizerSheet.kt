package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.platform.audio.EqualizerBandModel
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

    LumioBottomSheet(
        onDismissRequest = onDismiss,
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
                    // Presets Carousel & Voice Boost Chip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "PRESETS",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )

                        // Compact Voice Boost / Speech Clarity Toggle Chip
                        Surface(
                            onClick = { onToggleDialogueClarity(!equalizerState.isDialogueClarityEnabled) },
                            shape = LumioTheme.customShapes.pill,
                            color = if (equalizerState.isDialogueClarityEnabled && equalizerState.isEnabled) {
                                LumioTheme.colors.primary.copy(alpha = 0.20f)
                            } else {
                                LumioTheme.colors.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = 0.8.dp,
                                color = if (equalizerState.isDialogueClarityEnabled && equalizerState.isEnabled) {
                                    LumioTheme.colors.primary
                                } else {
                                    LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = if (equalizerState.isDialogueClarityEnabled && equalizerState.isEnabled) {
                                        LumioTheme.colors.primary
                                    } else {
                                        LumioTheme.colors.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Voice Boost",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (equalizerState.isDialogueClarityEnabled && equalizerState.isEnabled) {
                                        LumioTheme.colors.primary
                                    } else {
                                        LumioTheme.colors.onSurface
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (equalizerState.presets.isNotEmpty()) {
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

                    // 1. Graphic Equalizer: 5 Vertical Bands Side-by-Side with Glowing Curve
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LumioTheme.colors.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "GRAPHIC EQUALIZER",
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

                            Spacer(modifier = Modifier.height(10.dp))

                            val effectiveBands = if (equalizerState.bands.isNotEmpty()) {
                                equalizerState.bands
                            } else {
                                listOf(
                                    EqualizerBandModel(0, 60, "60 Hz", 0, "0 dB"),
                                    EqualizerBandModel(1, 230, "230 Hz", 0, "0 dB"),
                                    EqualizerBandModel(2, 910, "910 Hz", 0, "0 dB"),
                                    EqualizerBandModel(3, 3600, "3.6 kHz", 0, "0 dB"),
                                    EqualizerBandModel(4, 14000, "14 kHz", 0, "0 dB"),
                                )
                            }

                            EqualizerVerticalBandsGrid(
                                bands = effectiveBands,
                                isEnabled = equalizerState.isEnabled,
                                accentColor = LumioTheme.colors.primary,
                                onBandLevelChange = onBandLevelChange,
                            )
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

                            HorizontalDivider(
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

/**
 * 5 vertical equalizer band sliders side-by-side with a smooth glowing Bezier curve
 * connecting the slider thumbs across columns. Fits cleanly with zero clipping.
 */
@Composable
private fun EqualizerVerticalBandsGrid(
    bands: List<EqualizerBandModel>,
    isEnabled: Boolean,
    accentColor: Color,
    onBandLevelChange: (Int, Int) -> Unit,
    sliderHeight: Dp = 138.dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat()
        val columnWidthPx = totalWidthPx / bands.size.coerceAtLeast(1)
        val sliderHeightPx = with(density) { sliderHeight.toPx() }
        val topLabelHeightPx = with(density) { 26.dp.toPx() }

        // Points for the cubic Bezier curve connecting thumbs
        val thumbPoints = bands.mapIndexed { index, band ->
            val range = (band.maxMb - band.minMb).toFloat().coerceAtLeast(1f)
            val frac = ((band.levelMb - band.minMb) / range).coerceIn(0f, 1f)
            val cx = columnWidthPx * (index + 0.5f)
            val cy = topLabelHeightPx + (1f - frac) * sliderHeightPx
            Offset(cx, cy)
        }

        // Glowing Spline Background Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(sliderHeight + 52.dp),
        ) {
            if (isEnabled && thumbPoints.size >= 2) {
                val splinePath = Path().apply { addCatmullRomSpline(thumbPoints) }
                val baselineY = topLabelHeightPx + sliderHeightPx * 0.5f

                // 1. Ambient gradient area under/around curve
                val fillPath = Path().apply {
                    addCatmullRomSpline(thumbPoints)
                    lineTo(thumbPoints.last().x, baselineY)
                    lineTo(thumbPoints.first().x, baselineY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        startY = topLabelHeightPx,
                        endY = topLabelHeightPx + sliderHeightPx,
                    ),
                )

                // 2. Soft outer glow stroke
                drawPath(
                    path = splinePath,
                    color = accentColor.copy(alpha = 0.22f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // 3. Smooth cubic Bezier spline in accentColor.copy(alpha = 0.50f)
                drawPath(
                    path = splinePath,
                    color = accentColor.copy(alpha = 0.50f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }

        // 5 Vertical Slider Columns
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bands.forEach { band ->
                val range = (band.maxMb - band.minMb).toFloat().coerceAtLeast(1f)
                val frac = ((band.levelMb - band.minMb) / range).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Top: Formatted Gain Text (+4 dB, 0 dB, -2 dB)
                    Text(
                        text = band.formattedGain,
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (band.levelMb != 0 && isEnabled) {
                            accentColor
                        } else {
                            LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.height(22.dp),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Center: Vertical Slider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(sliderHeight)
                            .pointerInput(band.index, band.minMb, band.maxMb, isEnabled) {
                                if (!isEnabled) return@pointerInput
                                detectTapGestures { offset ->
                                    val newFrac = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                                    val rawLevel = (band.minMb + newFrac * range).roundToInt()
                                    val snapped = if (abs(rawLevel) < 70) 0 else rawLevel
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onBandLevelChange(band.index, snapped)
                                }
                            }
                            .pointerInput(band.index, band.minMb, band.maxMb, isEnabled) {
                                if (!isEnabled) return@pointerInput
                                detectVerticalDragGestures { change, _ ->
                                    change.consume()
                                    val newFrac = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                                    val rawLevel = (band.minMb + newFrac * range).roundToInt()
                                    val snapped = if (abs(rawLevel) < 70) 0 else rawLevel
                                    onBandLevelChange(band.index, snapped)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        // Vertical Track Background (4dp wide)
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.75f)),
                        )

                        // 0 dB Baseline Tick Mark (10dp wide horizontal dash)
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(1.5.dp)
                                .align(Alignment.Center)
                                .background(LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.40f)),
                        )

                        // Active Fill Bar (From 0 dB center to Thumb)
                        val baselineFraction = 0.5f
                        val fillStartFrac = minOf(frac, baselineFraction)
                        val fillEndFrac = maxOf(frac, baselineFraction)
                        val fillHeightFraction = (fillEndFrac - fillStartFrac).coerceIn(0f, 1f)

                        if (fillHeightFraction > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight(fillHeightFraction)
                                    .align(if (frac >= baselineFraction) Alignment.TopCenter else Alignment.BottomCenter)
                                    .offset {
                                        val offsetPx = if (frac >= baselineFraction) {
                                            (sliderHeightPx * (1f - frac)).roundToInt()
                                        } else {
                                            -(sliderHeightPx * frac).roundToInt()
                                        }
                                        IntOffset(0, offsetPx)
                                    }
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accentColor.copy(alpha = if (isEnabled) 0.85f else 0.35f)),
                            )
                        }

                        // Thumb Knob with glow
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset {
                                    val thumbY = (sliderHeightPx * (1f - frac) - with(density) { 9.dp.toPx() }).roundToInt()
                                    IntOffset(0, thumbY)
                                }
                                .size(18.dp)
                                .shadow(if (isEnabled) 4.dp else 0.dp, CircleShape)
                                .clip(CircleShape)
                                .background(if (isEnabled) accentColor else LumioTheme.colors.outline)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Bottom: Frequency Label (60Hz, 230Hz, 910Hz, 3.6k, 14k)
                    Text(
                        text = formatBandFreqLabel(band.centerFreqHz, band.formattedFreq),
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        ),
                        color = LumioTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Connects points using Catmull-Rom spline converted into cubic Bezier segments.
 */
private fun Path.addCatmullRomSpline(points: List<Offset>) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        moveTo(points[0].x, points[0].y)
        return
    }
    moveTo(points[0].x, points[0].y)
    for (i in 0 until points.size - 1) {
        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[(i + 2).coerceAtMost(points.size - 1)]

        val cp1x = p1.x + (p2.x - p0.x) / 6f
        val cp1y = p1.y + (p2.y - p0.y) / 6f
        val cp2x = p2.x - (p3.x - p1.x) / 6f
        val cp2y = p2.y - (p3.y - p1.y) / 6f

        cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
    }
}

/**
 * Formats center frequency into concise labels: 60Hz, 230Hz, 910Hz, 3.6k, 14k.
 */
private fun formatBandFreqLabel(centerFreqHz: Int, formattedFreq: String): String {
    return when {
        centerFreqHz in 50..80 -> "60Hz"
        centerFreqHz in 200..260 -> "230Hz"
        centerFreqHz in 800..1000 -> "910Hz"
        centerFreqHz in 3000..4000 -> "3.6k"
        centerFreqHz in 12000..16000 -> "14k"
        centerFreqHz >= 1000 -> {
            val khz = centerFreqHz / 1000f
            if (khz == khz.toLong().toFloat()) "${khz.toLong()}k" else "${khz}k"
        }
        else -> "${centerFreqHz}Hz"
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
