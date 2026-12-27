package org.lumio.media.subtitles

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.ByteArrayInputStream

class SubtitleParserTest {

    private val parser = SubtitleParser()

    @Test
    fun parseSrt_parsesCuesCorrectly() {
        val srtContent = """
            1
            00:00:01,000 --> 00:00:04,500
            Hello, welcome to Lumio!

            2
            00:00:05,000 --> 00:00:08,200
            Enjoy high-fidelity playback.
        """.trimIndent()

        val cues = parser.parseSrt(ByteArrayInputStream(srtContent.toByteArray()))

        assertThat(cues).hasSize(2)
        assertThat(cues[0].startTimeMs).isEqualTo(1000L)
        assertThat(cues[0].endTimeMs).isEqualTo(4500L)
        assertThat(cues[0].text).isEqualTo("Hello, welcome to Lumio!")

        assertThat(cues[1].startTimeMs).isEqualTo(5000L)
        assertThat(cues[1].endTimeMs).isEqualTo(8200L)
        assertThat(cues[1].text).isEqualTo("Enjoy high-fidelity playback.")
    }

    @Test
    fun parseVtt_parsesCuesCorrectly() {
        val vttContent = """
            WEBVTT

            NOTE This is a comment

            00:01.500 --> 00:04.000 align:center
            <b>Hello</b> from WebVTT!

            00:05.000 --> 00:08.500
            Second WebVTT subtitle line.
        """.trimIndent()

        val cues = parser.parseVtt(ByteArrayInputStream(vttContent.toByteArray()))

        assertThat(cues).hasSize(2)
        assertThat(cues[0].startTimeMs).isEqualTo(1500L)
        assertThat(cues[0].endTimeMs).isEqualTo(4000L)
        assertThat(cues[0].text).isEqualTo("Hello from WebVTT!")

        assertThat(cues[1].startTimeMs).isEqualTo(5000L)
        assertThat(cues[1].endTimeMs).isEqualTo(8500L)
        assertThat(cues[1].text).isEqualTo("Second WebVTT subtitle line.")
    }

    @Test
    fun parseAss_parsesCuesCorrectly() {
        val assContent = """
            [Script Info]
            Title: Lumio Test ASS

            [V4+ Styles]
            Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
            Style: Default,Arial,20,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,2,2,2,10,10,10,1

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:02.50,0:00:05.80,Default,,0,0,0,,{\an8}Anime subtitle line\Nwith newline\hand\hhard\hspace
            Dialogue: 0,0:00:06.00,0:00:09.10,Default,,0,0,0,,{\c&H00FFFF&}Second anime line
            Dialogue: 0,0:00:09.50,0:00:12.00,Default,,0,0,0,,{\p1}m 0 0 l 100 0 100 100 0 100{\p0}
            Dialogue: 0,0:00:12.50,0:00:15.00,Default,,0,0,0,,{\p1}m 0 0 l 10 10{\p0}Drawing prefix and real text
        """.trimIndent()

        val cues = parser.parseAss(ByteArrayInputStream(assContent.toByteArray()))

        assertThat(cues).hasSize(3)
        assertThat(cues[0].startTimeMs).isEqualTo(2500L)
        assertThat(cues[0].endTimeMs).isEqualTo(5800L)
        assertThat(cues[0].text).isEqualTo("Anime subtitle line\nwith newline and hard space")

        assertThat(cues[1].startTimeMs).isEqualTo(6000L)
        assertThat(cues[1].endTimeMs).isEqualTo(9100L)
        assertThat(cues[1].text).isEqualTo("Second anime line")

        // Cue 3 has drawing stripped and only text remains
        assertThat(cues[2].startTimeMs).isEqualTo(12500L)
        assertThat(cues[2].endTimeMs).isEqualTo(15000L)
        assertThat(cues[2].text).isEqualTo("Drawing prefix and real text")
    }

    @Test
    fun findActiveCue_findsCorrectCueAtTimestamp() {
        val cues = listOf(
            SubtitleCue(1000L, 3000L, "First"),
            SubtitleCue(5000L, 7000L, "Second"),
        )

        assertThat(parser.findActiveCue(cues, 500L)).isNull()
        assertThat(parser.findActiveCue(cues, 2000L)?.text).isEqualTo("First")
        assertThat(parser.findActiveCue(cues, 4000L)).isNull()
        assertThat(parser.findActiveCue(cues, 6000L)?.text).isEqualTo("Second")
        assertThat(parser.findActiveCue(cues, 8000L)).isNull()
    }
}
