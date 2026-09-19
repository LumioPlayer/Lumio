package org.lumio.data.repository

import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.database.dao.FavoriteDao
import org.lumio.data.database.dao.FolderDao
import org.lumio.data.database.dao.MediaDao
import org.lumio.data.database.dao.PlaybackPositionDao
import org.lumio.data.database.entity.MediaItemEntity
import org.lumio.data.database.entity.asEntity
import org.lumio.data.mediastore.MediaStoreScanner

class DefaultMediaRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockContext = mockk<android.content.Context>(relaxed = true)
    private val mockMediaDao = mockk<MediaDao>(relaxed = true)
    private val mockPositionDao = mockk<PlaybackPositionDao>(relaxed = true)
    private val mockFolderDao = mockk<FolderDao>(relaxed = true)
    private val mockFavoriteDao = mockk<FavoriteDao>(relaxed = true)
    private val mockPlaylistDao = mockk<org.lumio.data.database.dao.PlaylistDao>(relaxed = true)
    private val mockTrashDao = mockk<org.lumio.data.database.dao.TrashDao>(relaxed = true)
    private val mockVaultDao = mockk<org.lumio.data.database.dao.VaultDao>(relaxed = true)
    private val mockHistoryDao = mockk<org.lumio.data.database.dao.HistoryDao>(relaxed = true)
    private val mockScanner = mockk<MediaStoreScanner>(relaxed = true)
    private val mockThumbnailCache = mockk<org.lumio.data.thumbnail.ThumbnailCache>(relaxed = true)

    private lateinit var repository: DefaultMediaRepository

    @Before
    fun setUp() {
        coEvery { mockTrashDao.getTrashedIds() } returns flowOf(emptyList())
        coEvery { mockVaultDao.getVaultedIds() } returns flowOf(emptyList())

        repository = DefaultMediaRepository(
            context = mockContext,
            mediaDao = mockMediaDao,
            playbackPositionDao = mockPositionDao,
            folderDao = mockFolderDao,
            favoriteDao = mockFavoriteDao,
            playlistDao = mockPlaylistDao,
            trashDao = mockTrashDao,
            vaultDao = mockVaultDao,
            historyDao = mockHistoryDao,
            mediaStoreScanner = mockScanner,
            thumbnailCache = mockThumbnailCache,
            ioDispatcher = testDispatcher,
        )
    }

    @Test
    fun getAllMedia_mapsEntityToDomain() = runTest(testDispatcher) {
        val entity = MediaItemEntity(
            id = "media-1",
            title = "Test Media",
            durationMs = 5000L,
            sizeBytes = 1024L,
            width = 1920,
            height = 1080,
            container = "mp4",
            videoCodec = "h264",
            audioCodec = "aac",
            hdrFormat = null,
            frameRate = 30f,
            bitrate = 2000L,
            addedAt = 100L,
            modifiedAt = 200L,
            lastPlayedAt = null,
            folderId = "folder-1",
            folderName = "Movies",
        )
        coEvery { mockMediaDao.getAllMediaItems() } returns flowOf(listOf(entity))

        val result = repository.getAllMedia().first()
        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("media-1")
        assertThat(result[0].title).isEqualTo("Test Media")
        assertThat(result[0].formattedResolution).isEqualTo("1080p")
    }

    @Test
    fun savePlaybackPosition_upsertsPosition() = runTest(testDispatcher) {
        val position = PlaybackPosition(
            mediaItemId = "media-1",
            positionMs = 2500L,
            durationMs = 5000L,
        )

        repository.savePlaybackPosition(position)

        coVerify { mockPositionDao.upsertPosition(position.asEntity()) }
    }
}
