package org.lumio.core.designsystem.component.card

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme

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

/**
 * Modern Minimalist Folder Emblem:
 * Clean, free-floating Material 3 rounded folder icon without pseudo-3D gradients, fake pockets, or borders.
 */
@Composable
fun TactileFolderEmblem(
    category: FolderCategory = FolderCategory.GENERIC,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    customColor: Color? = LumioTheme.folderColor,
) {
    val glyphTint = customColor ?: LumioTheme.colors.onSurfaceVariant
    Icon(
        imageVector = Icons.Rounded.Folder,
        contentDescription = null,
        tint = glyphTint,
        modifier = modifier.size(size),
    )
}
