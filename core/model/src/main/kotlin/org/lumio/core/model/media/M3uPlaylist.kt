package org.lumio.core.model.media

import kotlinx.serialization.Serializable

@Serializable
data class M3uPlaylist(
    val title: String,
    val channels: List<M3uChannel>,
) {
    val totalChannels: Int
        get() = channels.size

    val groups: List<String>
        get() = channels.mapNotNull { it.groupTitle?.trim()?.ifBlank { null } }.distinct().sorted()

    fun toMediaItems(): List<MediaItem> = channels.map { it.toMediaItem() }
}
