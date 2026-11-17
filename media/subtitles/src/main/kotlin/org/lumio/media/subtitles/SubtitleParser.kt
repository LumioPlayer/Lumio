package org.lumio.media.subtitles

import java.io.InputStream
import java.nio.charset.Charset
import javax.inject.Inject
import javax.inject.Singleton

data class SubtitleCue(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val text: String,
)

@Singleton
class SubtitleParser @Inject constructor() {

    fun parse(inputStream: InputStream, extension: String, charset: Charset = Charsets.UTF_8): List<SubtitleCue> {
        val bytes = inputStream.readBytes()
        val effectiveCharset = if (charset == Charsets.UTF_8) detectCharset(bytes) else charset
        val stream = java.io.ByteArrayInputStream(bytes)
        return when (extension.lowercase().removePrefix(".")) {
            "vtt" -> parseVtt(stream, effectiveCharset)
            "ass", "ssa" -> parseAss(stream, effectiveCharset)
            else -> parseSrt(stream, effectiveCharset)
        }
    }

    private fun detectCharset(bytes: ByteArray): Charset {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return Charsets.UTF_8
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return Charsets.UTF_16BE
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return Charsets.UTF_16LE
        }
        return try {
            val decoder = Charsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            decoder.decode(java.nio.ByteBuffer.wrap(bytes))
            Charsets.UTF_8
        } catch (_: java.nio.charset.CharacterCodingException) {
            try {
                Charset.forName("windows-1252")
            } catch (_: Throwable) {
                Charsets.ISO_8859_1
            }
        }
    }

    fun parseSrt(inputStream: InputStream, charset: Charset = Charsets.UTF_8): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val lines = inputStream.bufferedReader(charset).readLines()
        var i = 0

        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) {
                i++
                continue
            }

            // Optional line number index
            if (line.toIntOrNull() != null && i + 1 < lines.size && lines[i + 1].contains("-->")) {
                i++
            }

            if (i < lines.size && lines[i].contains("-->")) {
                val timeLine = lines[i]
                val parts = timeLine.split("-->")
                if (parts.size == 2) {
                    val start = parseTimestamp(parts[0].trim())
                    val end = parseTimestamp(parts[1].trim().substringBefore(' '))
                    i++

                    val textBuilder = StringBuilder()
                    while (i < lines.size && lines[i].isNotBlank()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                        textBuilder.append(cleanSubtitleText(lines[i].trim()))
                        i++
                    }

                    if (start != null && end != null && textBuilder.isNotBlank()) {
                        cues.add(SubtitleCue(start, end, textBuilder.toString()))
                    }
                }
            }
            i++
        }
        return cues.sortedBy { it.startTimeMs }
    }

    fun parseVtt(inputStream: InputStream, charset: Charset = Charsets.UTF_8): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val lines = inputStream.bufferedReader(charset).readLines()
        var i = 0

        // Skip WEBVTT header and any comments
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("WEBVTT") || line.startsWith("NOTE") || line.isEmpty()) {
                i++
                continue
            }
            break
        }

        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty() || line.startsWith("NOTE")) {
                i++
                continue
            }

            // Check if next line contains --> or current line does
            val timeLine = if (line.contains("-->")) {
                line
            } else if (i + 1 < lines.size && lines[i + 1].contains("-->")) {
                i++
                lines[i].trim()
            } else {
                i++
                continue
            }

            val parts = timeLine.split("-->")
            if (parts.size == 2) {
                val start = parseTimestamp(parts[0].trim())
                // WebVTT may have cue settings after the end timestamp (e.g., "00:04.500 align:center")
                val endStr = parts[1].trim().split(Regex("\\s+")).firstOrNull() ?: ""
                val end = parseTimestamp(endStr)
                i++

                val textBuilder = StringBuilder()
                while (i < lines.size && lines[i].isNotBlank()) {
                    if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                    textBuilder.append(cleanSubtitleText(lines[i].trim()))
                    i++
                }

                if (start != null && end != null && textBuilder.isNotBlank()) {
                    cues.add(SubtitleCue(start, end, textBuilder.toString()))
                }
            } else {
                i++
            }
        }
        return cues.sortedBy { it.startTimeMs }
    }

    fun parseAss(inputStream: InputStream, charset: Charset = Charsets.UTF_8): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val lines = inputStream.bufferedReader(charset).readLines()

        var inEvents = false
        var startIndex = 1
        var endIndex = 2
        var textIndex = 9

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("[Events]", ignoreCase = true)) {
                inEvents = true
                continue
            }

            if (inEvents && trimmed.startsWith("[")) {
                // Next section reached
                break
            }

            if (inEvents && trimmed.startsWith("Format:", ignoreCase = true)) {
                val formatHeader = trimmed.substringAfter(":").split(",").map { it.trim().lowercase() }
                val sIdx = formatHeader.indexOf("start")
                val eIdx = formatHeader.indexOf("end")
                val tIdx = formatHeader.indexOf("text")
                if (sIdx != -1) startIndex = sIdx
                if (eIdx != -1) endIndex = eIdx
                if (tIdx != -1) textIndex = tIdx
                continue
            }

            if (inEvents && (trimmed.startsWith("Dialogue:", ignoreCase = true) || trimmed.startsWith("Comment:", ignoreCase = false))) {
                if (trimmed.startsWith("Comment:", ignoreCase = true)) continue

                val content = trimmed.substringAfter(":")
                // Dialogue fields are comma-separated up to textIndex, after which everything is text
                val fields = content.split(",", limit = textIndex + 1)
                if (fields.size > maxOf(startIndex, endIndex)) {
                    val startStr = fields.getOrNull(startIndex)?.trim() ?: ""
                    val endStr = fields.getOrNull(endIndex)?.trim() ?: ""
                    val rawText = fields.getOrNull(textIndex)?.trim() ?: ""

                    val start = parseAssTimestamp(startStr)
                    val end = parseAssTimestamp(endStr)

                    val cleanText = cleanAssText(rawText)
                    if (start != null && end != null && cleanText.isNotBlank()) {
                        cues.add(SubtitleCue(start, end, cleanText))
                    }
                }
            }
        }
        return cues.sortedBy { it.startTimeMs }
    }

    private fun cleanSubtitleText(text: String): String {
        // Strip common HTML/VTT tags like <b>, <i>, </u>, <c.color>, <v Voice>
        return text.replace(Regex("<[^>]*>"), "")
    }

    private fun cleanAssText(text: String): String {
        // ASS uses \N or \n for line breaks, \h for non-breaking space, and {...} for style overrides like {\an8}, {\c&H0000FF&}
        // Vector drawings start with {\p1..n} and end with {\p0}
        val withoutDrawings = text.replace(Regex("""\{\\p[1-9][0-9]*\}[\s\S]*?(?:\{\\p0\}|$)"""), "")
        return withoutDrawings
            .replace("\\N", "\n")
            .replace("\\n", "\n")
            .replace("\\h", " ")
            .replace(Regex("""\{[^}]*\}"""), "")
            .trim()
    }

    private fun parseTimestamp(timeStr: String): Long? {
        return try {
            val clean = timeStr.replace(',', '.')
            val parts = clean.split(":")
            when (parts.size) {
                3 -> {
                    // HH:MM:SS.mmm
                    val hours = parts[0].toLong()
                    val minutes = parts[1].toLong()
                    val secParts = parts[2].split(".")
                    val seconds = secParts[0].toLong()
                    val millis = if (secParts.size > 1) secParts[1].padEnd(3, '0').take(3).toLong() else 0L
                    (hours * 3600 + minutes * 60 + seconds) * 1000 + millis
                }
                2 -> {
                    // MM:SS.mmm
                    val minutes = parts[0].toLong()
                    val secParts = parts[1].split(".")
                    val seconds = secParts[0].toLong()
                    val millis = if (secParts.size > 1) secParts[1].padEnd(3, '0').take(3).toLong() else 0L
                    (minutes * 60 + seconds) * 1000 + millis
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseAssTimestamp(timeStr: String): Long? {
        return try {
            // Format: H:MM:SS.cs (e.g. 0:01:23.45)
            val parts = timeStr.split(":")
            if (parts.size == 3) {
                val hours = parts[0].toLong()
                val minutes = parts[1].toLong()
                val secParts = parts[2].split(".")
                val seconds = secParts[0].toLong()
                val centis = if (secParts.size > 1) secParts[1].padEnd(2, '0').take(2).toLong() else 0L
                (hours * 3600 + minutes * 60 + seconds) * 1000 + (centis * 10)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Binary search helper to find the active cue at a given timestamp in milliseconds.
     */
    fun findActiveCue(cues: List<SubtitleCue>, timeMs: Long): SubtitleCue? {
        if (cues.isEmpty()) return null
        var low = 0
        var high = cues.size - 1
        var candidateIndex = -1

        while (low <= high) {
            val mid = (low + high) ushr 1
            val cue = cues[mid]
            if (cue.startTimeMs <= timeMs) {
                candidateIndex = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        if (candidateIndex != -1) {
            for (idx in candidateIndex downTo (candidateIndex - 2).coerceAtLeast(0)) {
                val c = cues[idx]
                if (timeMs in c.startTimeMs..c.endTimeMs) {
                    return c
                }
            }
        }
        return null
    }
}
