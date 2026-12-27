package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.SyncAdjustmentMode

@Composable
fun FloatingSyncHud(
    syncMode: SyncAdjustmentMode,
    audioDelayMs: Long,
    subtitleDelayMs: Long,
    onAdjustSync: (Long) -> Unit,
    onResetSync: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentDelay = if (syncMode == SyncAdjustmentMode.AUDIO) audioDelayMs else subtitleDelayMs
    val modeLabel = if (syncMode == SyncAdjustmentMode.AUDIO) "Audio Sync" else "Subtitle Sync"
    val modeIcon = if (syncMode == SyncAdjustmentMode.AUDIO) Icons.Default.Audiotrack else Icons.Default.ClosedCaption
    val accentColor = LumioTheme.colors.primary

    Surface(
        shape = LumioTheme.customShapes.pill,
        color = Color.Black.copy(alpha = 0.88f),
        border = BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = 10.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = modeIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = modeLabel,
                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )

            // Current Delay Pill
            Surface(
                shape = LumioTheme.customShapes.pill,
                color = if (currentDelay != 0L) accentColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.12f),
            ) {
                Text(
                    text = "${if (currentDelay > 0) "+" else ""}${currentDelay}ms",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (currentDelay != 0L) accentColor else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Step adjustment buttons
            StepButton(label = "-50ms", onClick = { onAdjustSync(-50L) })
            StepButton(label = "-10ms", onClick = { onAdjustSync(-10L) })
            StepButton(label = "+10ms", onClick = { onAdjustSync(10L) })
            StepButton(label = "+50ms", onClick = { onAdjustSync(50L) })

            if (currentDelay != 0L) {
                TextButton(
                    onClick = onResetSync,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Reset",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Surface(
                onClick = onDismiss,
                shape = LumioTheme.customShapes.pill,
                color = accentColor.copy(alpha = 0.22f),
                border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = "Done",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Sync HUD",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = LumioTheme.customShapes.pill,
        color = Color.White.copy(alpha = 0.14f),
    ) {
        Text(
            text = label,
            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
        )
    }
}
