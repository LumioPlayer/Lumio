package org.lumio.media.subtitles

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.ByteArrayInputStream

class LrcParserTest {

    private val parser = LrcParser()

    @Test
    fun parse_standardLrc_parsesCorrectly() {
        val lrc = """
            [ti:Test Song]
            [ar:Test Artist]
            [al:Test Album]
            [00:12.50]First line of lyrics
            [00:18.20]Second line of lyrics
            [01:05.00]Chorus line
        """.trimIndent()

        val lyrics = parser.parse(ByteArrayInputStream(lrc.toByteArray()))

        assertThat(lyrics.isSynchronized).isTrue()
        assertThat(lyrics.lines).hasSize(3)
        assertThat(lyrics.lines[0].timestampMs).isEqualTo(12500L)
        assertThat(lyrics.lines[0].text).isEqualTo("First line of lyrics")
        assertThat(lyrics.lines[1].timestampMs).isEqualTo(18200L)
        assertThat(lyrics.lines[1].text).isEqualTo("Second line of lyrics")
        assertThat(lyrics.lines[2].timestampMs).isEqualTo(65000L)
        assertThat(lyrics.lines[2].text).isEqualTo("Chorus line")
    }

    @Test
    fun parse_multipleTimestampsOnSameLine_createsMultipleEntries() {
        val lrc = """
            [00:10.00][00:25.50]Repeated chorus hook
        """.trimIndent()

        val lyrics = parser.parse(lrc)

        assertThat(lyrics.lines).hasSize(2)
        assertThat(lyrics.lines[0].timestampMs).isEqualTo(10000L)
        assertThat(lyrics.lines[0].text).isEqualTo("Repeated chorus hook")
        assertThat(lyrics.lines[1].timestampMs).isEqualTo(25500L)
        assertThat(lyrics.lines[1].text).isEqualTo("Repeated chorus hook")
    }

    @Test
    fun parse_withOffset_appliesOffsetToTimestamps() {
        val lrc = """
            [offset:500]
            [00:05.00]Delayed line
        """.trimIndent()

        val lyrics = parser.parse(lrc)

        assertThat(lyrics.lines).hasSize(1)
        assertThat(lyrics.lines[0].timestampMs).isEqualTo(5500L)
        assertThat(lyrics.lines[0].text).isEqualTo("Delayed line")
    }

    @Test
    fun parse_threeDigitMilliseconds_parsesAccurately() {
        val lrc = """
            [01:02.345]Precise timing
        """.trimIndent()

        val lyrics = parser.parse(lrc)

        assertThat(lyrics.lines).hasSize(1)
        assertThat(lyrics.lines[0].timestampMs).isEqualTo(62345L)
        assertThat(lyrics.lines[0].text).isEqualTo("Precise timing")
    }

    @Test
    fun parse_unsynchronizedPlainText_returnsPlainText() {
        val text = """
            Line one without timestamps
            Line two without timestamps
            Line three
        """.trimIndent()

        val lyrics = parser.parse(text)

        assertThat(lyrics.isSynchronized).isFalse()
        assertThat(lyrics.isEmpty).isFalse()
        assertThat(lyrics.plainText).isEqualTo(text)
    }

    @Test
    fun parse_emptyInput_returnsEmptyLyrics() {
        val lyrics = parser.parse("")
        assertThat(lyrics.isEmpty).isTrue()
    }
}
