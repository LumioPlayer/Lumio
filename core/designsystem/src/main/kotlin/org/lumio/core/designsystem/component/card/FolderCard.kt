package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.common.util.FileSizeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder

fun getFolderCategoryIcon(folder: Folder): ImageVector {
    if (folder.isAudioOnly) return Icons.Default.MusicNote
    return getFolderCategoryIcon(folder.name)
}

fun getFolderCategoryIcon(folderName: String): ImageVector {
    val lower = folderName.lowercase()
    return when {
        "camera" in lower || "dcim" in lower -> Icons.Default.CameraAlt
        "download" in lower -> Icons.Default.Download
        "movie" in lower || "film" in lower || "cinema" in lower || "video" in lower -> Icons.Default.Movie
        "music" in lower || "audio" in lower || "song" in lower || "podcast" in lower || "album" in lower || "track" in lower || "sound" in lower -> Icons.Default.MusicNote
        "record" in lower || "screen" in lower -> Icons.Default.Videocam
        "picture" in lower || "photo" in lower || "snap" in lower -> Icons.Default.PhotoLibrary
        else -> Icons.Default.Folder
    }
}

@Composable
fun FolderCard(
    folder: Folder,
    onClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "folderCardScale",
    )

    val categoryIcon = getFolderCategoryIcon(folder)

    val baseModifier = if (modifier == Modifier) Modifier.width(160.dp) else modifier

    Column(
        modifier = baseModifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(folder) },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(LumioTheme.customShapes.mediaCard)
                .background(LumioTheme.colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            // Elegant Frosted Glass Center Folder Emblem
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumioTheme.colors.primaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(28.dp),
                )
            }

            // Material 3 Expressive Count Badge
            if (folder.itemCount > 0) {
                Surface(
                    shape = LumioTheme.customShapes.pill,
                    color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.85f),
                    border = null,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (folder.itemCount == 1) "1 item" else "${folder.itemCount} items",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

        Text(
            text = folder.name,
            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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
            style = LumioTheme.typography.labelSmall,
            color = LumioTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
