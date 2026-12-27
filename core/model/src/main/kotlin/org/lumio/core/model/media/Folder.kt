package org.lumio.core.model.media

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class Folder(
    val id: String,
    val name: String,
    val path: String,
    val uri: String,
    val parentId: String? = null,
    val itemCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val previewUris: List<String> = emptyList(),
    val isAudioOnly: Boolean = false,
    val lastModified: Long = 0L,
    val formattedSize: String = if (totalSizeBytes > 0) formatFolderSizeBytes(totalSizeBytes) else "",
)

private fun formatFolderSizeBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.getDefault(), "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.getDefault(), "%.1f KB", kb)
        else -> "$bytes B"
    }
}
