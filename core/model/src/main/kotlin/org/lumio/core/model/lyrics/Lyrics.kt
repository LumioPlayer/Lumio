package org.lumio.core.model.lyrics

import kotlinx.serialization.Serializable

@Serializable
data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

@Serializable
data class Lyrics(
    val id: Long? = null,
    val trackTitle: String,
    val artistName: String? = null,
    val albumName: String? = null,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null,
    val isSynced: Boolean = false,
)
