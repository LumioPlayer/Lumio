package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.common.util.FileSizeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.tactilePressEffect
import org.lumio.core.model.media.Folder

fun getFolderCategoryIcon(folder: Folder): ImageVector = Icons.Rounded.Folder

fun getFolderCategoryIcon(folderName: String): ImageVector = Icons.Rounded.Folder

@Composable
fun FolderCard(
    folder: Folder,
    onClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = if (modifier == Modifier) Modifier.fillMaxWidth() else modifier

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LumioTheme.colors.surfaceContainerLow,
        border = if (LumioTheme.cardGlassmorphism) {
            BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                ),
            )
        } else null,
        modifier = baseModifier
            .tactilePressEffect(interactionSource, pressedScale = LumioMotion.CardPressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(folder) },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = LumioTheme.folderColor ?: LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )

                if (folder.itemCount > 0) {
                    Text(
                        text = if (folder.itemCount == 1) "1 item" else "${folder.itemCount} items",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = folder.name,
                style = LumioTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val subtitle = buildString {
                if (folder.totalSizeBytes > 0L) {
                    append(FileSizeFormatter.formatBytes(folder.totalSizeBytes))
                }
                val relativePath = folder.path.substringAfter("/storage/emulated/0/").ifBlank { "" }
                if (relativePath.isNotBlank() && relativePath != folder.name) {
                    if (isNotEmpty()) append(" • ")
                    append(relativePath)
                }
            }.ifBlank {
                if (folder.itemCount > 0) "${folder.itemCount} items" else "Folder"
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = LumioTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
