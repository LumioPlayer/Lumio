package org.lumio.core.model.media

import kotlinx.serialization.Serializable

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
)
