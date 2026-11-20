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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun SpeedSheet(
    currentSpeed: Float,
    onSpeedSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val presets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    var sliderSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed) }

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        maxHeight = 220.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8)
                .padding(bottom = LumioTheme.spacing.space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Playback Speed",
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = "%.2fx".format(currentSpeed),
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = LumioTheme.colors.primary,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Preset Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presets.forEach { speed ->
                    val isSelected = kotlin.math.abs(speed - currentSpeed) < 0.04f
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(LumioTheme.customShapes.pill)
                            .clickable {
                                onSpeedSelect(speed)
                                onDismiss()
                            },
                        shape = LumioTheme.customShapes.pill,
                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.25f),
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
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Fine-grained continuous Slider
            Column {
                LumioThinSlider(
                    value = sliderSpeed,
                    onValueChange = {
                        sliderSpeed = it
                        onSpeedSelect((it * 20).toInt() / 20f)
                    },
                    valueRange = 0.25f..3.0f,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = "0.25x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                    Text(text = "1.0x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                    Text(text = "2.0x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                    Text(text = "3.0x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

