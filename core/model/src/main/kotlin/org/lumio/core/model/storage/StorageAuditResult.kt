package org.lumio.core.model.storage

import org.lumio.core.model.media.MediaItem

data class StorageAuditResult(
    val duplicateGroups: List<List<MediaItem>> = emptyList(),
    val ghostItems: List<MediaItem> = emptyList(),
    val reclaimableBytes: Long = 0L,
)
