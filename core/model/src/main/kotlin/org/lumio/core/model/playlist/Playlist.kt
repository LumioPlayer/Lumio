package org.lumio.core.model.playlist

import kotlinx.serialization.Serializable

@Serializable
data class Playlist(
    val id: String,
    val title: String,
    val description: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val itemCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val isSmart: Boolean = false,
)

@Serializable
data class PlaylistEntry(
    val playlistId: String,
    val mediaItemId: String,
    val position: Int,
    val addedAt: Long = 0L,
)
