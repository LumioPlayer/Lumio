package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.lumio.core.common.util.FileSizeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder

fun getFolderCategoryIcon(folderName: String): ImageVector {
    val lower = folderName.lowercase()
    return when {
        "camera" in lower || "dcim" in lower -> Icons.Default.CameraAlt
        "download" in lower -> Icons.Default.Download
        "movie" in lower || "film" in lower || "cinema" in lower || "video" in lower -> Icons.Default.Movie
        "music" in lower || "audio" in lower || "song" in lower -> Icons.Default.MusicNote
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

    val categoryIcon = getFolderCategoryIcon(folder.name)
    val hasThumbnails = folder.previewUris.isNotEmpty()

    Column(
        modifier = modifier
            .width(160.dp)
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
                .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f)),
        ) {
            when {
                folder.previewUris.size >= 2 -> {
                    // Multi-thumbnail Dynamic Mosaic Layout
                    Row(modifier = Modifier.fillMaxSize()) {
                        // 62% Primary Preview
                        Box(
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight(),
                        ) {
                            AsyncImage(
                                model = folder.previewUris[0],
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Spacer(
                            modifier = Modifier
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(LumioTheme.colors.surface),
                        )

                        // 38% Secondary Previews
                        Column(
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                AsyncImage(
                                    model = folder.previewUris[1],
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (folder.previewUris.size >= 3) {
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.5.dp)
                                        .background(LumioTheme.colors.surface),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                ) {
                                    AsyncImage(
                                        model = folder.previewUris[2],
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
                folder.previewUris.size == 1 -> {
                    // Single Full-bleed Cover Thumbnail
                    AsyncImage(
                        model = folder.previewUris[0],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    // Modern Material 3 Tonal Card for folders without scanned media yet
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.85f),
                                        LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.95f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = LumioTheme.colors.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(50.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Gradient Scrim when images are displayed
            if (hasThumbnails) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.70f),
                                ),
                            ),
                        ),
                )
            }

            // Material 3 Expressive Count Badge
            if (folder.itemCount > 0) {
                Surface(
                    shape = LumioTheme.customShapes.pill,
                    color = if (hasThumbnails) Color.Black.copy(alpha = 0.65f) else LumioTheme.colors.surface.copy(alpha = 0.90f),
                    border = BorderStroke(
                        width = 0.5.dp,
                        color = if (hasThumbnails) Color.White.copy(alpha = 0.25f) else LumioTheme.colors.outlineVariant.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = if (folder.itemCount == 1) "1 item" else "${folder.itemCount} items",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = if (hasThumbnails) Color.White else LumioTheme.colors.onSurface,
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
