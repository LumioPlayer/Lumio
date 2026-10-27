package org.lumio.media.network

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.lumio.core.model.media.toMediaItem

class M3uParserTest {

    @Test
    fun testStandardIptvPlaylistParsing() {
        val m3uContent = """
            #EXTM3U url-tvg="http://example.com/epg.xml"
            #EXTINF:-1 tvg-id="cnn.us" tvg-name="CNN" tvg-logo="https://example.com/cnn.png" group-title="News",CNN International HD
            https://stream.example.com/cnn/live.m3u8
            #EXTINF:180 tvg-id="espn.us" tvg-name="ESPN" tvg-logo="https://example.com/espn.png" group-title="Sports",ESPN HD
            https://stream.example.com/espn/live.ts
        """.trimIndent()

        val playlist = M3uParser.parse(m3uContent)

        assertThat(playlist.channels).hasSize(2)

        val ch1 = playlist.channels[0]
        assertThat(ch1.id).isEqualTo("cnn.us")
        assertThat(ch1.title).isEqualTo("CNN International HD")
        assertThat(ch1.streamUrl).isEqualTo("https://stream.example.com/cnn/live.m3u8")
        assertThat(ch1.logoUrl).isEqualTo("https://example.com/cnn.png")
        assertThat(ch1.groupTitle).isEqualTo("News")
        assertThat(ch1.durationSeconds).isEqualTo(-1L)
        assertThat(ch1.tvgId).isEqualTo("cnn.us")

        val ch2 = playlist.channels[1]
        assertThat(ch2.id).isEqualTo("espn.us")
        assertThat(ch2.title).isEqualTo("ESPN HD")
        assertThat(ch2.streamUrl).isEqualTo("https://stream.example.com/espn/live.ts")
        assertThat(ch2.logoUrl).isEqualTo("https://example.com/espn.png")
        assertThat(ch2.groupTitle).isEqualTo("Sports")
        assertThat(ch2.durationSeconds).isEqualTo(180L)

        assertThat(playlist.groups).containsExactly("News", "Sports").inOrder()
    }

    @Test
    fun testRelativeUrlResolution() {
        val m3uContent = """
            #EXTM3U
            #EXTINF:-1 group-title="Local",Channel One
            stream1/live.m3u8
            #EXTINF:-1 group-title="Local",Channel Two
            /live/ch2.ts
        """.trimIndent()

        val playlist = M3uParser.parse(m3uContent, baseUrl = "https://tv.example.com/playlists/iptv.m3u")

        assertThat(playlist.channels).hasSize(2)
        assertThat(playlist.channels[0].streamUrl).isEqualTo("https://tv.example.com/playlists/stream1/live.m3u8")
        assertThat(playlist.channels[1].streamUrl).isEqualTo("https://tv.example.com/live/ch2.ts")
    }

    @Test
    fun testUtf8ChannelNamesAndMultiLineFormatting() {
        val m3uContent = """
            #EXTM3U
            #EXTINF:-1 tvg-id="aljazeera.ar" group-title="الأخبار",الجزيرة الإخبارية HD
            https://stream.example.com/aljazeera.m3u8
            #EXTINF:-1 tvg-id="tokyo.jp" group-title="エンタメ",テレビ東京 📺
            https://stream.example.com/tokyo.m3u8
        """.trimIndent()

        val playlist = M3uParser.parse(m3uContent)

        assertThat(playlist.channels).hasSize(2)
        assertThat(playlist.channels[0].title).isEqualTo("الجزيرة الإخبارية HD")
        assertThat(playlist.channels[0].groupTitle).isEqualTo("الأخبار")
        assertThat(playlist.channels[1].title).isEqualTo("テレビ東京 📺")
        assertThat(playlist.channels[1].groupTitle).isEqualTo("エンタメ")
    }

    @Test
    fun testMalformedLinesAndComments() {
        val m3uContent = """
            #EXTM3U
            # This is an arbitrary comment
            # Some unparsed metadata: #EXTVLCOPT:http-user-agent=CustomUA
            #EXTINF:invalid-duration tvg-name="Fallback Channel Name"
            https://stream.example.com/fallback.m3u8

            #EXTINF:-1 tvg-id="orphaned-without-url"
            #EXTINF:-1 tvg-id="valid",Channel After Empty Lines
            https://stream.example.com/valid.m3u8
        """.trimIndent()

        val playlist = M3uParser.parse(m3uContent)

        assertThat(playlist.channels).hasSize(2)
        assertThat(playlist.channels[0].title).isEqualTo("Fallback Channel Name")
        assertThat(playlist.channels[0].durationSeconds).isEqualTo(-1L)
        assertThat(playlist.channels[1].title).isEqualTo("Channel After Empty Lines")
        assertThat(playlist.channels[1].id).isEqualTo("valid")
    }

    @Test
    fun testEmptyAndInvalidInputHandling() {
        assertThat(M3uParser.parse("").channels).isEmpty()
        assertThat(M3uParser.parse("   \n\n  ").channels).isEmpty()
        assertThat(M3uParser.parse("This is just plain text with no directives").channels).isEmpty()
    }

    @Test
    fun testChannelToMediaItemConversion() {
        val channel = org.lumio.core.model.media.M3uChannel(
            id = "stream-1",
            title = "Live HD 1",
            streamUrl = "https://example.com/live/ch1.m3u8",
            groupTitle = "Entertainment",
            durationSeconds = -1L,
        )

        val mediaItem = channel.toMediaItem()
        assertThat(mediaItem.id).isEqualTo("stream-1")
        assertThat(mediaItem.title).isEqualTo("Live HD 1")
        assertThat(mediaItem.uri).isEqualTo("https://example.com/live/ch1.m3u8")
        assertThat(mediaItem.mimeType).isEqualTo("application/x-mpegURL")
        assertThat(mediaItem.artist).isEqualTo("Entertainment")
        assertThat(mediaItem.folderName).isEqualTo("IPTV")
    }

    @Test
    fun testSmbProtocolRejectionWithFeedback() = runBlocking {
        val provider = MediaSourceProvider()
        val result = provider.inspectAndResolveStream("smb://192.168.1.100/share/video.mp4")

        assertThat(result.isValid).isFalse()
        assertThat(result.directStreamUri).isEqualTo("smb://192.168.1.100/share/video.mp4")
        assertThat(result.errorMessage).isNotNull()
        assertThat(result.errorMessage).contains("SMB network streaming is currently unsupported")
    }
}
