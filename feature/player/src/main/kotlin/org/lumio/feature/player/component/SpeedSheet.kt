package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun SpeedSheet(
    currentSpeed: Float,
    onSpeedSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val presets = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
    var sliderSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed) }

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        maxHeight = 220.dp,
        dragHandle = null,
        containerColor = Color(0xFF141418).copy(alpha = 0.94f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 6.dp),
        ) {
            // Header Row: Title + Tap-to-reset 1.00x badge + Dismiss (X)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Playback Speed",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isDefaultSpeed = kotlin.math.abs(currentSpeed - 1.0f) < 0.01f
                    // Tap-to-reset badge with haptic tick
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSpeedSelect(1.0f)
                        },
                        shape = LumioTheme.customShapes.pill,
                        color = if (!isDefaultSpeed) LumioTheme.colors.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (!isDefaultSpeed) LumioTheme.colors.primary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.15f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "%.2fx".format(currentSpeed),
                                style = LumioTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (!isDefaultSpeed) LumioTheme.colors.primary else Color.White,
                            )
                            if (!isDefaultSpeed) {
                                Text(
                                    text = "Reset",
                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = LumioTheme.colors.primary.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    // Dismiss (X) button
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Preset Chips: 0.5x, 1.0x, 1.25x, 1.5x, 2.0x, 3.0x
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presets.forEach { speed ->
                    val isSelected = kotlin.math.abs(speed - currentSpeed) < 0.02f
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(LumioTheme.customShapes.pill)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSpeedSelect(speed)
                            },
                        shape = LumioTheme.customShapes.pill,
                        color = if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.12f),
                        ),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${speed}x",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isSelected) LumioTheme.colors.onPrimary else Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fine adjustment row: Stepper -0.05 | Smooth Slider (0.25x to 4.0x) | Stepper +0.05
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Stepper button -0.05
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val next = (((currentSpeed - 0.05f) * 20).roundToInt() / 20f).coerceIn(0.25f, 4.0f)
                        onSpeedSelect(next)
                    },
                    shape = LumioTheme.customShapes.pill,
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier.height(34.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "-0.05",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                    }
                }

                // Smooth tick slider (0.25x to 4.0x)
                Box(modifier = Modifier.weight(1f)) {
                    LumioThinSlider(
                        value = sliderSpeed.coerceIn(0.25f, 4.0f),
                        onValueChange = { newVal ->
                            sliderSpeed = newVal
                            val stepped = (((newVal * 20).roundToInt()) / 20f).coerceIn(0.25f, 4.0f)
                            onSpeedSelect(stepped)
                        },
                        valueRange = 0.25f..4.0f,
                        activeTrackColor = LumioTheme.colors.primary,
                        thumbColor = LumioTheme.colors.primary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Stepper button +0.05
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val next = (((currentSpeed + 0.05f) * 20).roundToInt() / 20f).coerceIn(0.25f, 4.0f)
                        onSpeedSelect(next)
                    },
                    shape = LumioTheme.customShapes.pill,
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier.height(34.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+0.05",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                    }
                }
            }

            // Range indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "0.25x",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.5f),
                )
                Text(
                    text = "1.00x",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.5f),
                )
                Text(
                    text = "2.00x",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.5f),
                )
                Text(
                    text = "4.00x",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.5f),
                )
            }
        }
    }
}
