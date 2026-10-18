package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.VideoResizeMode

@Composable
fun AspectRatioSheet(
    currentMode: VideoResizeMode,
    onModeSelect: (VideoResizeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val modes = listOf(
        VideoResizeMode.FIT to "Fit",
        VideoResizeMode.CROP to "Zoom",
        VideoResizeMode.FILL to "Stretch",
        VideoResizeMode.RATIO_16_9 to "16:9",
        VideoResizeMode.RATIO_4_3 to "4:3",
        VideoResizeMode.ORIGINAL to "Original",
    )

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        maxHeight = 130.dp,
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
                    text = "Aspect Ratio",
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = when (currentMode) {
                        VideoResizeMode.FIT -> "Fit to Screen"
                        VideoResizeMode.CROP -> "Zoom to Fill"
                        VideoResizeMode.FILL -> "Stretched"
                        VideoResizeMode.RATIO_16_9 -> "16:9"
                        VideoResizeMode.RATIO_4_3 -> "4:3"
                        VideoResizeMode.ORIGINAL -> "Original"
                    },
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.primary,
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                modes.forEach { (mode, title) ->
                    val isSelected = mode == currentMode
                    Surface(
                        onClick = {
                            onModeSelect(mode)
                            onDismiss()
                        },
                        shape = LumioTheme.customShapes.pill,
                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

