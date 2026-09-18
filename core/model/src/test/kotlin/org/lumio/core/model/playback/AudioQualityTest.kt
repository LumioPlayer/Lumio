package org.lumio.core.model.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.lumio.core.model.media.MediaItem

class AudioQualityTest {

    @Test
    fun flac_96kHz_resolvesAsHiResLossless() {
        val item = MediaItem(
            id = "flac-1",
            title = "Symphony No. 5",
            path = "/storage/Music/symphony.flac",
            mimeType = "audio/flac",
        )
        val track = TrackInfo(
            id = "t1",
            type = TrackType.AUDIO,
            codec = "audio/flac",
            channels = 2,
            sampleRate = 96000,
            bitrate = 3000000L,
        )

        val quality = AudioQualityResolver.resolve(item, track)
        assertThat(quality.tier).isEqualTo(AudioQualityTier.HI_RES_LOSSLESS)
        assertThat(quality.isHiRes).isTrue()
        assertThat(quality.isLossless).isTrue()
        assertThat(quality.sampleRateFormatted).isEqualTo("96 kHz")
        assertThat(quality.formatFormatted).isEqualTo("FLAC")
        assertThat(quality.channelLayoutFormatted).isEqualTo("Stereo")
    }

    @Test
    fun flac_44_1kHz_resolvesAsLossless() {
        val item = MediaItem(
            id = "flac-2",
            title = "Studio Album",
            path = "/storage/Music/album.flac",
            mimeType = "audio/flac",
        )
        val track = TrackInfo(
            id = "t2",
            type = TrackType.AUDIO,
            codec = "audio/flac",
            channels = 2,
            sampleRate = 44100,
            bitrate = 1411200L,
        )

        val quality = AudioQualityResolver.resolve(item, track)
        assertThat(quality.tier).isEqualTo(AudioQualityTier.LOSSLESS)
        assertThat(quality.isHiRes).isFalse()
        assertThat(quality.isLossless).isTrue()
        assertThat(quality.sampleRateFormatted).isEqualTo("44.1 kHz")
        assertThat(quality.formatFormatted).isEqualTo("FLAC")
    }

    @Test
    fun dsd_file_resolvesAsHiResLossless() {
        val item = MediaItem(
            id = "dsd-1",
            title = "Acoustic Session",
            path = "/storage/Music/track.dsf",
            mimeType = "audio/dsd",
        )
        val track = TrackInfo(
            id = "t3",
            type = TrackType.AUDIO,
            codec = "audio/dsd",
            channels = 2,
            sampleRate = 2822400,
        )

        val quality = AudioQualityResolver.resolve(item, track)
        assertThat(quality.tier).isEqualTo(AudioQualityTier.HI_RES_LOSSLESS)
        assertThat(quality.formatFormatted).isEqualTo("DSD")
        assertThat(quality.bitDepthFormatted).isEqualTo("1-bit")
    }

    @Test
    fun mp3_320kbps_resolvesAsHighQuality() {
        val item = MediaItem(
            id = "mp3-1",
            title = "Pop Hit",
            path = "/storage/Music/song.mp3",
            mimeType = "audio/mpeg",
            bitrate = 320000L,
        )
        val track = TrackInfo(
            id = "t4",
            type = TrackType.AUDIO,
            codec = "audio/mpeg",
            channels = 2,
            sampleRate = 44100,
            bitrate = 320000L,
        )

        val quality = AudioQualityResolver.resolve(item, track)
        assertThat(quality.tier).isEqualTo(AudioQualityTier.HIGH_QUALITY)
        assertThat(quality.isHiRes).isFalse()
        assertThat(quality.isLossless).isFalse()
        assertThat(quality.formatFormatted).isEqualTo("MP3")
        assertThat(quality.bitrateFormatted).isEqualTo("320 kbps")
    }

    @Test
    fun aac_128kbps_resolvesAsStandard() {
        val item = MediaItem(
            id = "aac-1",
            title = "Radio Stream",
            path = "/storage/Music/voice.m4a",
            mimeType = "audio/mp4",
            bitrate = 128000L,
        )
        val track = TrackInfo(
            id = "t5",
            type = TrackType.AUDIO,
            codec = "audio/mp4a-latm",
            channels = 2,
            sampleRate = 44100,
            bitrate = 128000L,
        )

        val quality = AudioQualityResolver.resolve(item, track)
        assertThat(quality.tier).isEqualTo(AudioQualityTier.STANDARD)
        assertThat(quality.isHiRes).isFalse()
        assertThat(quality.isLossless).isFalse()
        assertThat(quality.formatFormatted).isEqualTo("AAC")
    }
}
