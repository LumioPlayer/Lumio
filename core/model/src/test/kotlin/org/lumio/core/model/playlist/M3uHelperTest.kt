package org.lumio.core.model.playlist

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.lumio.core.model.media.MediaItem

class M3uHelperTest {

    @Test
    fun generateM3u8_createsStandardExtendedM3u() {
        val items = listOf(
            MediaItem(
                id = "1",
                title = "Song A",
                artist = "Artist A",
                durationMs = 180_000L,
                path = "/storage/emulated/0/Music/songA.mp3",
            ),
            MediaItem(
                id = "2",
                title = "Song B",
                durationMs = 65_000L,
                uri = "content://media/external/audio/media/2",
            ),
        )

        val output = M3uHelper.generateM3u8("My Playlist", items)

        assertThat(output).contains("#EXTM3U")
        assertThat(output).contains("#EXTENC:UTF-8")
        assertThat(output).contains("#PLAYLIST:My Playlist")
        assertThat(output).contains("#EXTINF:180,Artist A - Song A")
        assertThat(output).contains("/storage/emulated/0/Music/songA.mp3")
        assertThat(output).contains("#EXTINF:65,Song B")
        assertThat(output).contains("content://media/external/audio/media/2")
    }

    @Test
    fun parseM3u_parsesMetadataAndTracks() {
        val m3uContent = """
            #EXTM3U
            #PLAYLIST:Roadtrip Mix
            
            #EXTINF:210,Queen - Bohemian Rhapsody
            /music/queen/bohemian.mp3
            
            #EXTINF:195,Hotel California
            content://media/audio/123
        """.trimIndent()

        val parsed = M3uHelper.parseM3u(m3uContent, fallbackTitle = "Fallback")

        assertThat(parsed.title).isEqualTo("Roadtrip Mix")
        assertThat(parsed.tracks).hasSize(2)

        val first = parsed.tracks[0]
        assertThat(first.title).isEqualTo("Bohemian Rhapsody")
        assertThat(first.artist).isEqualTo("Queen")
        assertThat(first.durationSeconds).isEqualTo(210L)
        assertThat(first.pathOrUrl).isEqualTo("/music/queen/bohemian.mp3")

        val second = parsed.tracks[1]
        assertThat(second.title).isEqualTo("Hotel California")
        assertThat(second.artist).isNull()
        assertThat(second.durationSeconds).isEqualTo(195L)
        assertThat(second.pathOrUrl).isEqualTo("content://media/audio/123")
    }

    @Test
    fun parseM3u_handlesSimpleM3uWithoutHeaderOrMetadata() {
        val m3uContent = """
            /storage/music/track1.flac
            /storage/music/track2.mp3
        """.trimIndent()

        val parsed = M3uHelper.parseM3u(m3uContent, fallbackTitle = "Custom Fallback")

        assertThat(parsed.title).isEqualTo("Custom Fallback")
        assertThat(parsed.tracks).hasSize(2)
        assertThat(parsed.tracks[0].title).isEqualTo("track1")
        assertThat(parsed.tracks[0].pathOrUrl).isEqualTo("/storage/music/track1.flac")
        assertThat(parsed.tracks[1].title).isEqualTo("track2")
        assertThat(parsed.tracks[1].pathOrUrl).isEqualTo("/storage/music/track2.mp3")
    }
}
