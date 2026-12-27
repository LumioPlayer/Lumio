package org.lumio.feature.player.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    val (contentColor, icon) = when (qualityInfo.tier) {
        AudioQualityTier.HI_RES_LOSSLESS -> Pair(Color(0xFFFBBF24), Icons.Default.AutoAwesome)
        AudioQualityTier.LOSSLESS -> Pair(Color(0xFF22D3EE), Icons.Default.GraphicEq)
        AudioQualityTier.HIGH_QUALITY -> Pair(LumioTheme.colors.onSurfaceVariant, Icons.Default.HighQuality)
        AudioQualityTier.STANDARD -> Pair(LumioTheme.colors.onSurfaceVariant, Icons.Default.GraphicEq)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = qualityInfo.fullSummary.uppercase(),
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}
