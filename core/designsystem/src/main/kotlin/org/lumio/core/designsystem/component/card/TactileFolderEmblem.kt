package org.lumio.core.designsystem.component.card

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder

enum class FolderCategory {
    VIDEO,
    AUDIO,
    CAMERA,
    DOWNLOAD,
    GENERIC,
}

fun resolveFolderCategory(folderName: String, isAudioOnly: Boolean = false): FolderCategory {
    if (isAudioOnly) return FolderCategory.AUDIO
    val lower = folderName.lowercase()
    return when {
        "camera" in lower || "dcim" in lower -> FolderCategory.CAMERA
        "download" in lower -> FolderCategory.DOWNLOAD
        "movie" in lower || "film" in lower || "cinema" in lower || "video" in lower || "series" in lower || "tv" in lower -> FolderCategory.VIDEO
        "music" in lower || "audio" in lower || "song" in lower || "podcast" in lower || "album" in lower || "track" in lower || "sound" in lower -> FolderCategory.AUDIO
        else -> FolderCategory.GENERIC
    }
}

fun getCategoryGlyph(category: FolderCategory): ImageVector {
    return when (category) {
        FolderCategory.VIDEO -> Icons.Default.Movie
        FolderCategory.AUDIO -> Icons.Default.MusicNote
        FolderCategory.CAMERA -> Icons.Default.CameraAlt
        FolderCategory.DOWNLOAD -> Icons.Default.Download
        FolderCategory.GENERIC -> Icons.Default.Folder
    }
}

/**
 * Bespoke Tactile Folder Emblem:
 * Multi-layer geometry with rear tab flap, back plate, and elevated front pocket with embossed category glyph.
 */
@Composable
fun TactileFolderEmblem(
    category: FolderCategory,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    customColor: Color? = LumioTheme.folderColor,
) {
    val glyph = getCategoryGlyph(category)

    val rearTabColor = customColor?.copy(alpha = 0.25f) ?: Color(0xFF1E1E22)
    val pocketGradient = if (customColor != null) {
        Brush.verticalGradient(listOf(customColor.copy(alpha = 0.36f), Color(0xFF141417)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF27272A), Color(0xFF141417)))
    }
    val glyphTint = customColor ?: Color(0xFFE4E4E7)

    val tabCornerRadius = (size * 0.08f).coerceAtLeast(3.dp)
    val bodyCornerRadius = (size * 0.12f).coerceAtLeast(4.dp)
    val pocketCornerRadius = (size * 0.12f).coerceAtLeast(4.dp)

    Box(
        modifier = modifier
            .size(size)
    ) {
        // 1. Rear Tab Flap (Upper Left)
        Box(
            modifier = Modifier
                .width(size * 0.44f)
                .height(size * 0.32f)
                .align(Alignment.TopStart)
                .clip(RoundedCornerShape(topStart = tabCornerRadius, topEnd = tabCornerRadius))
                .background(rearTabColor)
                .border(
                    width = 0.5.dp,
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(topStart = tabCornerRadius, topEnd = tabCornerRadius),
                ),
        )

        // 2. Main Back Plate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(size * 0.82f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 0.dp, topEnd = bodyCornerRadius, bottomStart = bodyCornerRadius, bottomEnd = bodyCornerRadius))
                .background(rearTabColor.copy(alpha = 0.95f))
                .border(
                    width = 0.5.dp,
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(topStart = 0.dp, topEnd = bodyCornerRadius, bottomStart = bodyCornerRadius, bottomEnd = bodyCornerRadius),
                ),
        )

        // 3. Elevated Front Pocket (Foreground)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(size * 0.68f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = pocketCornerRadius, topEnd = pocketCornerRadius, bottomStart = pocketCornerRadius, bottomEnd = pocketCornerRadius))
                .background(pocketGradient)
                .border(
                    width = 0.6.dp,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(topStart = pocketCornerRadius, topEnd = pocketCornerRadius, bottomStart = pocketCornerRadius, bottomEnd = pocketCornerRadius),
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Embossed Category Icon in center
            Icon(
                imageVector = glyph,
                contentDescription = null,
                tint = glyphTint,
                modifier = Modifier.size(size * 0.38f),
            )
        }
    }
}
