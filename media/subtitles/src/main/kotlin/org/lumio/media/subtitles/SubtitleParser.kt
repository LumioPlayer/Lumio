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
                    val start = parseSrtTimestamp(parts[0].trim())
                    val end = parseSrtTimestamp(parts[1].trim())
                    i++

                    val textBuilder = StringBuilder()
                    while (i < lines.size && lines[i].isNotBlank()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                        textBuilder.append(lines[i].trim())
                        i++
                    }

                    if (start != null && end != null) {
                        cues.add(SubtitleCue(start, end, textBuilder.toString()))
                    }
                }
            }
            i++
        }
        return cues
    }

    private fun parseSrtTimestamp(timeStr: String): Long? {
        return try {
            val clean = timeStr.replace(',', '.')
            val parts = clean.split(":")
            if (parts.size == 3) {
                val hours = parts[0].toLong()
                val minutes = parts[1].toLong()
                val secParts = parts[2].split(".")
                val seconds = secParts[0].toLong()
                val millis = if (secParts.size > 1) secParts[1].padEnd(3, '0').take(3).toLong() else 0L

                (hours * 3600 + minutes * 60 + seconds) * 1000 + millis
            } else null
        } catch (e: Exception) {
            null
        }
    }
}
