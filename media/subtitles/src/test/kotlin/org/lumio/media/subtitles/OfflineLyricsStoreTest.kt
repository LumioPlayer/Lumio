package org.lumio.media.subtitles

import android.content.Context
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.media.LyricLine
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
import java.io.File
import java.nio.file.Files

class OfflineLyricsStoreTest {

    private lateinit var tempDir: File
    private lateinit var store: OfflineLyricsStore
    private val mockContext = mockk<Context>(relaxed = true)

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("lyrics_test").toFile()
        every { mockContext.filesDir } returns tempDir
        store = OfflineLyricsStore(mockContext)
        store.customDir = tempDir
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun saveLyrics_and_getLyrics_returnsPersistedLyrics() = runTest {
        val item = MediaItem(id = "track-1", title = "Midnight City", artist = "M83", path = "/music/m83.mp3")
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestampMs = 12000L, text = "Waiting in a car"),
                LyricLine(timestampMs = 15000L, text = "Waiting for a ride in the dark"),
            ),
        )

        // Initially no lyrics
        assertThat(store.getLyrics(item)).isNull()

        // Save
        store.saveLyrics(item, lyrics)

        // Retrieve
        val loaded = store.getLyrics(item)
        assertThat(loaded).isNotNull()
        assertThat(loaded!!.lines).hasSize(2)
        assertThat(loaded.lines[0].text).isEqualTo("Waiting in a car")
        assertThat(loaded.lines[0].timestampMs).isEqualTo(12000L)
    }

    @Test
    fun getLyrics_matchesByMetadata_whenIdDiffers() = runTest {
        val originalItem = MediaItem(id = "track-old", title = "Starboy", artist = "The Weeknd", path = "/sdcard/old.mp3")
        val reindexedItem = MediaItem(id = "track-new", title = "Starboy", artist = "The Weeknd", path = "/music/new.mp3")
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestampMs = 5000L, text = "I'm tryna put you in the worst mood, ah"),
            ),
        )

        store.saveLyrics(originalItem, lyrics)

        // Track with different ID & path should still resolve from offline cache via artist + title metadata!
        val resolved = store.getLyrics(reindexedItem)
        assertThat(resolved).isNotNull()
        assertThat(resolved!!.lines[0].text).isEqualTo("I'm tryna put you in the worst mood, ah")
    }

    @Test
    fun removeLyrics_deletesCachedEntries() = runTest {
        val item = MediaItem(id = "track-del", title = "Delete Me", artist = "Tester")
        val lyrics = Lyrics(lines = listOf(LyricLine(1000L, "Sample")))

        store.saveLyrics(item, lyrics)
        assertThat(store.getLyrics(item)).isNotNull()

        store.removeLyrics(item)
        assertThat(store.getLyrics(item)).isNull()
    }

    @Test
    fun clearCache_emptiesStorage() = runTest {
        val item1 = MediaItem(id = "t1", title = "Song 1")
        val item2 = MediaItem(id = "t2", title = "Song 2")
        val lyrics = Lyrics(lines = listOf(LyricLine(1000L, "Text")))

        store.saveLyrics(item1, lyrics)
        store.saveLyrics(item2, lyrics)
        assertThat(store.getCacheSizeBytes()).isGreaterThan(0L)

        store.clearCache()
        assertThat(store.getCacheSizeBytes()).isEqualTo(0L)
        assertThat(store.getLyrics(item1)).isNull()
        assertThat(store.getLyrics(item2)).isNull()
    }
}
