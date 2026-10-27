package org.lumio.core.model.playlist

import kotlinx.serialization.Serializable

const val SMART_PLAYLIST_RECENTLY_ADDED = "smart_recently_added"
const val SMART_PLAYLIST_CONTINUE_WATCHING = "smart_continue_watching"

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
    val artworkUris: List<String> = emptyList(),
)

@Serializable
data class PlaylistEntry(
    val playlistId: String,
    val mediaItemId: String,
    val position: Int,
    val addedAt: Long = 0L,
)
