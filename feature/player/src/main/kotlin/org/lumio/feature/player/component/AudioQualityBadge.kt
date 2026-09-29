package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.playback.AudioQualityInfo
import org.lumio.core.model.playback.AudioQualityTier

@Composable
fun AudioQualityBadge(
    qualityInfo: AudioQualityInfo,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    val (badgeBg, borderStroke, contentColor, icon) = when (qualityInfo.tier) {
        AudioQualityTier.HI_RES_LOSSLESS -> {
            val bg = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFF59E0B).copy(alpha = 0.22f),
                    Color(0xFFD97706).copy(alpha = 0.16f),
                ),
            )
            val stroke = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f))
            val textCol = Color(0xFFFBBF24)
            val ic = Icons.Default.AutoAwesome
            Quadruple(bg, stroke, textCol, ic)
        }
        AudioQualityTier.LOSSLESS -> {
            val bg = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF06B6D4).copy(alpha = 0.20f),
                    Color(0xFF0891B2).copy(alpha = 0.14f),
                ),
            )
            val stroke = BorderStroke(1.dp, Color(0xFF06B6D4).copy(alpha = 0.50f))
            val textCol = Color(0xFF22D3EE)
            val ic = Icons.Default.GraphicEq
            Quadruple(bg, stroke, textCol, ic)
        }
        AudioQualityTier.HIGH_QUALITY -> {
            val bg = Brush.horizontalGradient(
                colors = listOf(
                    LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.85f),
                    LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.85f),
                ),
            )
            val stroke = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f))
            val textCol = LumioTheme.colors.onSurfaceVariant
            val ic = Icons.Default.HighQuality
            Quadruple(bg, stroke, textCol, ic)
        }
        AudioQualityTier.STANDARD -> {
            val bg = Brush.horizontalGradient(
                colors = listOf(
                    LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.70f),
                    LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.70f),
                ),
            )
            val stroke = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.25f))
            val textCol = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f)
            val ic = Icons.Default.GraphicEq
            Quadruple(bg, stroke, textCol, ic)
        }
    }

    Surface(
        shape = LumioTheme.customShapes.pill,
        border = borderStroke,
        color = Color.Transparent,
        modifier = modifier
            .clip(LumioTheme.customShapes.pill)
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .background(badgeBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = qualityInfo.fullSummary.uppercase(),
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
