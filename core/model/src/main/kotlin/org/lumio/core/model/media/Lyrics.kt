package org.lumio.core.model.media

import kotlinx.serialization.Serializable

@Serializable
data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

@Serializable
data class Lyrics(
    val lines: List<LyricLine> = emptyList(),
    val plainText: String? = null,
) {
    val isEmpty: Boolean
        get() = lines.isEmpty() && plainText.isNullOrBlank()

    val isSynchronized: Boolean
        get() = lines.isNotEmpty()
}
