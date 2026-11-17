package org.lumio.data.repository

import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.database.dao.FavoriteDao
import org.lumio.data.database.dao.FolderDao
import org.lumio.data.database.dao.MediaDao
import org.lumio.data.database.dao.PlaybackPositionDao
import org.lumio.data.database.dao.PlaylistArtworkEntry
import org.lumio.data.database.dao.PlaylistWithStats
import org.lumio.data.database.entity.MediaItemEntity
import org.lumio.data.database.entity.asEntity
import org.lumio.data.mediastore.MediaStoreScanner

class DefaultMediaRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val mockMediaDao = mockk<MediaDao>(relaxed = true)
    private val mockPositionDao = mockk<PlaybackPositionDao>(relaxed = true)
    private val mockFolderDao = mockk<FolderDao>(relaxed = true)
    private val mockFavoriteDao = mockk<FavoriteDao>(relaxed = true)
    private val mockPlaylistDao = mockk<org.lumio.data.database.dao.PlaylistDao>(relaxed = true)
    private val mockTrashDao = mockk<org.lumio.data.database.dao.TrashDao>(relaxed = true)
    private val mockHistoryDao = mockk<org.lumio.data.database.dao.HistoryDao>(relaxed = true)
    private val mockScanner = mockk<MediaStoreScanner>(relaxed = true)
    private val mockThumbnailCache = mockk<org.lumio.data.thumbnail.ThumbnailCache>(relaxed = true)

    private lateinit var repository: DefaultMediaRepository

    private fun createRepository(): DefaultMediaRepository {
        return DefaultMediaRepository(
            mediaDao = mockMediaDao,
            playbackPositionDao = mockPositionDao,
            folderDao = mockFolderDao,
            favoriteDao = mockFavoriteDao,
            playlistDao = mockPlaylistDao,
            trashDao = mockTrashDao,
            historyDao = mockHistoryDao,
            mediaStoreScanner = mockScanner,
            thumbnailCache = mockThumbnailCache,
            ioDispatcher = testDispatcher,
        )
    }

    @Before
    fun setUp() {
        coEvery { mockTrashDao.getTrashedIds() } returns flowOf(emptyList())
        coEvery { mockMediaDao.getAllMediaItems() } returns flowOf(emptyList())
        coEvery { mockMediaDao.getRecentlyAdded(any()) } returns flowOf(emptyList())
        coEvery { mockMediaDao.getContinueWatching(any(), any(), any(), any()) } returns flowOf(emptyList())
        repository = createRepository()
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
        repository = createRepository()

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

    @Test
    fun deleteMediaItem_deletesFromAllDaosAndCache() = runTest(testDispatcher) {
        repository.deleteMediaItem("media-1")

        coVerify { mockMediaDao.deleteMediaItem("media-1") }
        coVerify { mockPositionDao.deletePosition("media-1") }
        coVerify { mockFavoriteDao.removeFavorite("media-1") }
        coVerify { mockHistoryDao.deleteHistoryForMedia("media-1") }
        coVerify { mockThumbnailCache.remove("media-1") }
    }

    @Test
    fun deleteMediaItemFromDatabaseOnly_deletesFromAllDaosAndCache() = runTest(testDispatcher) {
        repository.deleteMediaItemFromDatabaseOnly("media-1")

        coVerify { mockMediaDao.deleteMediaItem("media-1") }
        coVerify { mockPositionDao.deletePosition("media-1") }
        coVerify { mockFavoriteDao.removeFavorite("media-1") }
        coVerify { mockHistoryDao.deleteHistoryForMedia("media-1") }
        coVerify { mockThumbnailCache.remove("media-1") }
    }

    @Test
    fun getPlaylists_combinesStatsAndArtworkCollage() = runTest(testDispatcher) {
        val stats = listOf(
            PlaylistWithStats(
                id = "pl-1",
                title = "Driving Beats",
                description = "Synthwave and rock",
                createdAt = 1000L,
                updatedAt = 2000L,
                isSmart = false,
                itemCount = 6,
                totalDurationMs = 720000L,
            ),
        )
        val artworks = listOf(
            PlaylistArtworkEntry(playlistId = "pl-1", artworkUri = "content://media/1"),
            PlaylistArtworkEntry(playlistId = "pl-1", artworkUri = "content://media/2"),
            PlaylistArtworkEntry(playlistId = "pl-1", artworkUri = "content://media/3"),
            PlaylistArtworkEntry(playlistId = "pl-1", artworkUri = "content://media/4"),
            PlaylistArtworkEntry(playlistId = "pl-1", artworkUri = "content://media/5"),
        )
        coEvery { mockPlaylistDao.getAllPlaylistsWithStats() } returns flowOf(stats)
        coEvery { mockPlaylistDao.getAllPlaylistArtworks() } returns flowOf(artworks)

        val result = repository.getPlaylists().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("pl-1")
        assertThat(result[0].itemCount).isEqualTo(6)
        assertThat(result[0].totalDurationMs).isEqualTo(720000L)
        assertThat(result[0].artworkUris).containsExactly(
            "content://media/1",
            "content://media/2",
            "content://media/3",
            "content://media/4",
        ).inOrder()
    }

    @Test
    fun getPlaylist_combinesStatsAndArtworks() = runTest(testDispatcher) {
        val stats = PlaylistWithStats(
            id = "pl-2",
            title = "Chill Study",
            description = null,
            createdAt = 1000L,
            updatedAt = 2000L,
            itemCount = 2,
            totalDurationMs = 300000L,
        )
        val artworks = listOf("content://media/10", "content://media/11")
        coEvery { mockPlaylistDao.getPlaylistWithStats("pl-2") } returns flowOf(stats)
        coEvery { mockPlaylistDao.getPlaylistArtworks("pl-2") } returns flowOf(artworks)

        val result = repository.getPlaylist("pl-2").first()

        assertThat(result).isNotNull()
        assertThat(result?.id).isEqualTo("pl-2")
        assertThat(result?.itemCount).isEqualTo(2)
        assertThat(result?.totalDurationMs).isEqualTo(300000L)
        assertThat(result?.artworkUris).containsExactly(
            "content://media/10",
            "content://media/11",
        ).inOrder()
    }

    @Test
    fun importM3uPlaylist_matchesTracksAndCreatesPlaylist() = runTest(testDispatcher) {
        val mediaEntity1 = MediaItemEntity(
            id = "track-1",
            title = "Midnight City",
            durationMs = 240000L,
            sizeBytes = 1000L,
            width = null,
            height = null,
            container = "mp3",
            videoCodec = null,
            audioCodec = "mp3",
            hdrFormat = null,
            frameRate = null,
            bitrate = null,
            addedAt = 1000L,
            modifiedAt = 1000L,
            lastPlayedAt = null,
            folderId = "music",
            path = "/storage/emulated/0/Music/Midnight_City.mp3",
            uri = "content://media/1",
        )
        coEvery { mockMediaDao.getAllMediaItems() } returns flowOf(listOf(mediaEntity1))
        coEvery { mockPlaylistDao.upsertPlaylist(any()) } returns Unit
        coEvery { mockPlaylistDao.insertEntries(any()) } returns Unit

        val m3u = """
            #EXTM3U
            #PLAYLIST:Synthwave Hits
            #EXTINF:240,M83 - Midnight City
            /storage/emulated/0/Music/Midnight_City.mp3
        """.trimIndent()

        val createdId = repository.importM3uPlaylist("My Playlist", m3u)

        assertThat(createdId).isNotEmpty()
        coVerify { mockPlaylistDao.upsertPlaylist(match { it.title == "Synthwave Hits" }) }
        coVerify { mockPlaylistDao.insertEntries(match { it.size == 1 && it[0].mediaItemId == "track-1" }) }
    }

    @Test
    fun rescanMedia_doesNotPruneNetworkStreamsOrSafUris() = runTest(testDispatcher) {
        val streamItem = MediaItemEntity(
            id = "stream-1",
            title = "IPTV Live Stream",
            durationMs = 0L,
            sizeBytes = 0L,
            width = null,
            height = null,
            container = "m3u8",
            videoCodec = null,
            audioCodec = null,
            hdrFormat = null,
            frameRate = null,
            bitrate = null,
            addedAt = 1000L,
            modifiedAt = 1000L,
            lastPlayedAt = null,
            folderId = "streams",
            path = "https://example.com/live.m3u8",
            uri = "https://example.com/live.m3u8",
        )
        val safItem = MediaItemEntity(
            id = "saf-1",
            title = "SAF Document Video",
            durationMs = 60000L,
            sizeBytes = 1024L,
            width = 1920,
            height = 1080,
            container = "mp4",
            videoCodec = null,
            audioCodec = null,
            hdrFormat = null,
            frameRate = null,
            bitrate = null,
            addedAt = 1000L,
            modifiedAt = 1000L,
            lastPlayedAt = null,
            folderId = "saf",
            path = "",
            uri = "content://com.android.providers.downloads.documents/document/123",
        )
        coEvery { mockMediaDao.getAllMediaItems() } returns flowOf(listOf(streamItem, safItem))
        coEvery { mockMediaDao.getAllItemIds() } returns listOf("stream-1", "saf-1")
        coEvery { mockScanner.performFullScan(any()) } returns org.lumio.data.mediastore.ScanResult(
            items = emptyList(),
            files = emptyList(),
            folders = emptyList(),
        )

        repository.rescanMedia()

        // Neither the network stream nor the SAF document item should be pruned/deleted
        coVerify(exactly = 0) { mockMediaDao.deleteMediaItems(any()) }
    }
}
