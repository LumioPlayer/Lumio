package org.lumio.core.model.history

import kotlinx.serialization.Serializable

@Serializable
data class WatchHistoryItem(
    val mediaItemId: String,
    val playedAt: Long,
    val durationWatchedMs: Long,
    val completedPercentage: Float,
)
