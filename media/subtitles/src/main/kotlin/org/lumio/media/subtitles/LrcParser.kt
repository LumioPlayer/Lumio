package org.lumio.media.subtitles

import org.lumio.core.model.media.LyricLine
import org.lumio.core.model.media.Lyrics
import java.io.InputStream
import java.nio.charset.Charset
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LrcParser @Inject constructor() {

    private val timePattern = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val offsetPattern = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\]", Pattern.CASE_INSENSITIVE)

    fun parse(inputStream: InputStream, charset: Charset = Charsets.UTF_8): Lyrics {
        val lines = inputStream.bufferedReader(charset).readLines()
        return parseLines(lines)
    }

    fun parse(text: String): Lyrics {
        val lines = text.lines()
        return parseLines(lines)
    }

    private fun parseLines(rawLines: List<String>): Lyrics {
        val lyricLines = mutableListOf<LyricLine>()
        val plainLines = mutableListOf<String>()
        var offsetMs = 0L

        // First pass: detect offset if present
        for (raw in rawLines) {
            val trimmed = raw.trim()
            val offsetMatcher = offsetPattern.matcher(trimmed)
            if (offsetMatcher.find()) {
                try {
                    offsetMs = offsetMatcher.group(1)?.toLong() ?: 0L
                } catch (_: Exception) {}
            }
        }

        for (raw in rawLines) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue

            // Check if line contains timestamp(s)
            val matcher = timePattern.matcher(trimmed)
            val timestamps = mutableListOf<Long>()

            while (matcher.find()) {
                val min = matcher.group(1)?.toLongOrNull() ?: 0L
                val sec = matcher.group(2)?.toLongOrNull() ?: 0L
                val fracStr = matcher.group(3)
                val ms = if (fracStr != null) {
                    when (fracStr.length) {
                        1 -> fracStr.toLong() * 100
                        2 -> fracStr.toLong() * 10
                        3 -> fracStr.toLong()
                        else -> fracStr.take(3).toLong()
                    }
                } else 0L

                val totalMs = (min * 60 + sec) * 1000 + ms + offsetMs
                timestamps.add(totalMs.coerceAtLeast(0L))
            }

            if (timestamps.isNotEmpty()) {
                val text = timePattern.matcher(trimmed).replaceAll("").trim()
                for (ts in timestamps) {
                    lyricLines.add(LyricLine(timestampMs = ts, text = text))
                }
            } else {
                // Ignore metadata tags like [ti:Title], [ar:Artist], [al:Album], [by:...], [re:...], [ve:...]
                if (!trimmed.startsWith("[") || !trimmed.endsWith("]") || !trimmed.contains(":")) {
                    plainLines.add(trimmed)
                }
            }
        }

        lyricLines.sortBy { it.timestampMs }

        val plainText = if (lyricLines.isEmpty() && plainLines.isNotEmpty()) {
            plainLines.joinToString("\n")
        } else null

        return Lyrics(lines = lyricLines, plainText = plainText)
    }
}
