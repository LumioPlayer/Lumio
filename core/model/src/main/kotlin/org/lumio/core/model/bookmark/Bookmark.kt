package org.lumio.core.model.bookmark

import kotlinx.serialization.Serializable

@Serializable
data class Bookmark(
    val id: String,
    val mediaItemId: String,
    val timestampMs: Long,
    val label: String? = null,
    val createdAt: Long = 0L,
)
