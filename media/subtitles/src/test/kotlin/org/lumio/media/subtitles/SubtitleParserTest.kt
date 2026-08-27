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
}
