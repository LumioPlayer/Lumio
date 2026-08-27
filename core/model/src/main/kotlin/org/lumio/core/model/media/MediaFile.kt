package org.lumio.core.model.media

import kotlinx.serialization.Serializable

@Serializable
data class MediaFile(
    val id: String,
    val mediaItemId: String,
    val uri: String,
    val path: String? = null,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val isLocal: Boolean = true,
    val mimeType: String? = null,
)
