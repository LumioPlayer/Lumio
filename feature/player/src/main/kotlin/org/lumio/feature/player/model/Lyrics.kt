package org.lumio.feature.player.model

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

data class Lyrics(
    val id: Long? = null,
    val trackTitle: String,
    val artistName: String? = null,
    val albumName: String? = null,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null,
    val isSynced: Boolean = false,
)

sealed interface LyricsResult {
    data class Success(val lyrics: Lyrics) : LyricsResult
    data object NotFound : LyricsResult
    data object Offline : LyricsResult
}

