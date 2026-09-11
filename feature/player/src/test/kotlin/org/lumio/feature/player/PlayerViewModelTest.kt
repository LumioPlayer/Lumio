package org.lumio.feature.player

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.model.playlist.Playlist
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.MockPlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import kotlin.time.Duration.Companion.seconds

private class FakeMediaRepository : MediaRepository {
    val items = MutableStateFlow<List<MediaItem>>(emptyList())
    val positions = MutableStateFlow<Map<String, PlaybackPosition>>(emptyMap())
    val favorites = MutableStateFlow<List<MediaItem>>(emptyList())
    val folders = MutableStateFlow<List<Folder>>(emptyList())

    override fun getAllMedia(): Flow<List<MediaItem>> = items
    override fun getMediaItem(id: String): Flow<MediaItem?> = items.map { it.firstOrNull { m -> m.id == id } }
    override fun getMediaUri(id: String): Flow<String?> = items.map { it.firstOrNull { m -> m.id == id }?.uri }
    override fun getContinueWatching(): Flow<List<MediaItem>> = items
    override fun getWatchHistory(): Flow<List<MediaItem>> = items
    override fun getRecentlyAdded(): Flow<List<MediaItem>> = items
    override fun getFolders(): Flow<List<Folder>> = folders
    override fun getMediaByFolder(folderId: String): Flow<List<MediaItem>> = flowOf(emptyList())
    override fun getFavorites(): Flow<List<MediaItem>> = favorites
    override fun getPlaybackPosition(mediaItemId: String): Flow<PlaybackPosition?> = positions.map { it[mediaItemId] }
    override fun getAllPlaybackPositions(): Flow<Map<String, PlaybackPosition>> = positions
    override suspend fun savePlaybackPosition(position: PlaybackPosition) {
        positions.value = positions.value + (position.mediaItemId to position)
    }
    override suspend fun clearPlaybackPosition(mediaItemId: String) {
        positions.value = positions.value - mediaItemId
    }
    override suspend fun toggleFavorite(mediaItemId: String) {
        val current = favorites.value
        if (current.any { it.id == mediaItemId }) {
            favorites.value = current.filter { it.id != mediaItemId }
        } else {
            val item = items.value.firstOrNull { it.id == mediaItemId }
            if (item != null) favorites.value = current + item
        }
    }
    override suspend fun rescanMedia() {}
    override suspend fun clearWatchHistory() { positions.value = emptyMap() }
    override fun getPlaylists(): Flow<List<Playlist>> = flowOf(emptyList())
    override suspend fun createPlaylist(title: String, description: String?): String = "p1"
    override suspend fun deletePlaylist(id: String) {}
    override suspend fun addMediaToPlaylist(playlistId: String, mediaItemId: String) {}
    override fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>> = flowOf(emptyList())
}

private class FakeUserDataRepository : UserDataRepository {
    val prefs = MutableStateFlow(UserPreferences())
    override val userPreferences: Flow<UserPreferences> = prefs
    override suspend fun setTheme(theme: org.lumio.data.datastore.model.ThemeConfig) {}
    override suspend fun setDynamicColor(enabled: Boolean) {}
    override suspend fun setPlaybackSpeed(speed: Float) {}
    override suspend fun setDecoderPriority(priority: org.lumio.data.datastore.model.DecoderPriority) {}
    override suspend fun setEnginePreference(preference: org.lumio.core.model.playback.EnginePreference) {}
    override suspend fun setDebugOverlayEnabled(enabled: Boolean) {}
    override suspend fun setCrashReportingOptIn(enabled: Boolean) {}
    override suspend fun setDoubleTapSeekSeconds(seconds: Int) {}
    override suspend fun setEdgeGesturesEnabled(enabled: Boolean) {}
    override suspend fun setBrightnessGestureEnabled(enabled: Boolean) {}
    override suspend fun setVolumeGestureEnabled(enabled: Boolean) {}
    override suspend fun setSeekGestureEnabled(enabled: Boolean) {}
    override suspend fun setSubtitleFontSize(sizeSp: Int) {}
    override suspend fun setSubtitleEncoding(encoding: String) {}
    override suspend fun setVolumeBoostLimit(limit: Int) {}
    override suspend fun setDefaultAspectRatio(aspectRatio: String) {}
    override suspend fun setSleepTimerMinutes(minutes: Int) {}
    override suspend fun setWatchHistoryEnabled(enabled: Boolean) {}
    override suspend fun setDefaultAudioDelayMs(delayMs: Long) {}
    override suspend fun setAudioNormalization(enabled: Boolean) {}
    override suspend fun setOnboardingCompleted(completed: Boolean) {}
    override suspend fun setViewMode(viewMode: String) {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockEngine = MockPlaybackEngine()
    private val fakeMediaRepo = FakeMediaRepository()
    private val fakeUserDataRepo = FakeUserDataRepository()
    private val savedStateHandle = SavedStateHandle()

    private lateinit var viewModel: PlayerViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        viewModel = PlayerViewModel(
            playbackEngine = mockEngine,
            mediaRepository = fakeMediaRepo,
            userDataRepository = fakeUserDataRepo,
            savedStateHandle = savedStateHandle,
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun tearDown() {
        viewModel.onCleared()
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_isIdle() {
        val state = viewModel.uiState.value
        assertThat(state.playbackState).isEqualTo(PlaybackState.Idle)
        assertThat(state.isLocked).isFalse()
        assertThat(state.isControlsVisible).isTrue()
    }

    @Test
    fun loadMedia_loadsEngineWithSavedPosition() = runTest(testDispatcher) {
        val testItem = MediaItem(id = "item-101", title = "Test Video", durationMs = 120_000L)
        val savedPosition = PlaybackPosition(mediaItemId = "item-101", positionMs = 15_000L, durationMs = 120_000L)

        fakeMediaRepo.items.value = listOf(testItem)
        fakeMediaRepo.positions.value = mapOf("item-101" to savedPosition)

        viewModel.loadMedia("item-101")
        runCurrent()

        assertThat(mockEngine.lastLoadedUri).isEqualTo("item-101")
        assertThat(mockEngine.position.value).isEqualTo(15.seconds)
        assertThat(viewModel.uiState.value.mediaItem).isEqualTo(testItem)
    }

    @Test
    fun toggleLock_togglesLockAndHidesControls() {
        viewModel.toggleLock()
        assertThat(viewModel.uiState.value.isLocked).isTrue()
        assertThat(viewModel.uiState.value.isControlsVisible).isFalse()

        viewModel.toggleLock()
        assertThat(viewModel.uiState.value.isLocked).isFalse()
        assertThat(viewModel.uiState.value.isControlsVisible).isTrue()
    }

    @Test
    fun setSpeed_updatesEngineAndUiState() {
        viewModel.setSpeed(1.5f)
        assertThat(mockEngine.playbackSpeed).isEqualTo(1.5f)
        assertThat(viewModel.uiState.value.playbackSpeed).isEqualTo(1.5f)
    }

    @Test
    fun setResizeMode_updatesUiState() {
        viewModel.setResizeMode(VideoResizeMode.RATIO_16_9)
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.RATIO_16_9)
        viewModel.setResizeMode(VideoResizeMode.CROP)
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.CROP)
    }

    @Test
    fun setSleepTimer_updatesUiState() {
        viewModel.setSleepTimer(30)
        assertThat(viewModel.uiState.value.sleepTimerRemainingMinutes).isEqualTo(30)
        viewModel.setSleepTimer(null)
        assertThat(viewModel.uiState.value.sleepTimerRemainingMinutes).isNull()
    }

    @Test
    fun queueNavigation_updatesQueueAndIndex() = runTest(testDispatcher) {
        val track1 = MediaItem(id = "t1", title = "Track 1")
        val track2 = MediaItem(id = "t2", title = "Track 2")
        fakeMediaRepo.items.value = listOf(track1, track2)

        viewModel.loadMedia("t1")
        runCurrent()

        assertThat(viewModel.uiState.value.currentIndex).isEqualTo(0)
        viewModel.playNext()
        runCurrent()

        assertThat(viewModel.uiState.value.currentIndex).isEqualTo(1)
        assertThat(viewModel.uiState.value.mediaItem?.id).isEqualTo("t2")

        viewModel.playPrevious()
        runCurrent()

        assertThat(viewModel.uiState.value.currentIndex).isEqualTo(0)
        assertThat(viewModel.uiState.value.mediaItem?.id).isEqualTo("t1")
    }

    @Test
    fun toggleShuffleAndRepeat_updatesEngine() = runTest(testDispatcher) {
        viewModel.toggleShuffle()
        runCurrent()
        assertThat(viewModel.uiState.value.isShuffleEnabled).isTrue()

        // First toggle: OFF -> ALL
        viewModel.toggleRepeat()
        runCurrent()
        assertThat(viewModel.uiState.value.repeatMode).isEqualTo(org.lumio.media.playback.api.RepeatMode.ALL)
        assertThat(viewModel.uiState.value.isRepeatOneEnabled).isFalse()

        // Second toggle: ALL -> ONE
        viewModel.toggleRepeat()
        runCurrent()
        assertThat(viewModel.uiState.value.repeatMode).isEqualTo(org.lumio.media.playback.api.RepeatMode.ONE)
        assertThat(viewModel.uiState.value.isRepeatOneEnabled).isTrue()

        // Third toggle: ONE -> OFF
        viewModel.toggleRepeat()
        runCurrent()
        assertThat(viewModel.uiState.value.repeatMode).isEqualTo(org.lumio.media.playback.api.RepeatMode.OFF)
        assertThat(viewModel.uiState.value.isRepeatOneEnabled).isFalse()
    }

    @Test
    fun seekTo_and_seekBy_additiveRapidSeeks() = runTest(testDispatcher) {
        val testItem = MediaItem(id = "item-101", title = "Test Video", durationMs = 3600_000L)
        fakeMediaRepo.items.value = listOf(testItem)
        viewModel.loadMedia("item-101")
        runCurrent()

        // SeekTo 24 minutes (1440000ms)
        val twentyFourMinutes = 1440.seconds
        viewModel.seekTo(twentyFourMinutes)
        assertThat(viewModel.uiState.value.currentPosition).isEqualTo(twentyFourMinutes)
        assertThat(mockEngine.position.value).isEqualTo(twentyFourMinutes)

        // Rapid seekBy +10s twice should be additive (24m 20s)
        viewModel.seekBy(10.seconds)
        assertThat(viewModel.uiState.value.currentPosition).isEqualTo(1450.seconds)

        viewModel.seekBy(10.seconds)
        assertThat(viewModel.uiState.value.currentPosition).isEqualTo(1460.seconds)
        assertThat(mockEngine.position.value).isEqualTo(1460.seconds)
    }

    @Test
    fun seekTo_updatesEngineAndUiState() = runTest(testDispatcher) {
        viewModel.seekTo(15.seconds)
        runCurrent()
        assertThat(mockEngine.position.value).isEqualTo(15.seconds)
        assertThat(viewModel.uiState.value.currentPosition).isEqualTo(15.seconds)
    }

    @Test
    fun seekBy_updatesEngineAndUiStateWithinBounds() = runTest(testDispatcher) {
        mockEngine.mutableDuration.value = 100.seconds
        runCurrent()

        viewModel.seekTo(20.seconds)
        runCurrent()

        viewModel.seekBy(10.seconds)
        runCurrent()
        assertThat(viewModel.uiState.value.currentPosition).isEqualTo(30.seconds)
        assertThat(mockEngine.position.value).isEqualTo(30.seconds)

        // Seek backwards beyond zero clamps to zero
        viewModel.seekBy((-50).seconds)
        runCurrent()
        assertThat(viewModel.uiState.value.currentPosition).isEqualTo(0.seconds)
        assertThat(mockEngine.position.value).isEqualTo(0.seconds)
    }

    @Test
    fun loadMedia_enqueuesOnlySameFolderMedia() = runTest(testDispatcher) {
        val anime1 = MediaItem(id = "anime-1", title = "Episode 1", folderId = "folder-anime", mimeType = "video/mp4")
        val anime2 = MediaItem(id = "anime-2", title = "Episode 2", folderId = "folder-anime", mimeType = "video/mp4")
        val cameraVideo = MediaItem(id = "cam-1", title = "Trip", folderId = "folder-camera", mimeType = "video/mp4")
        val musicTrack = MediaItem(id = "music-1", title = "Song", folderId = "folder-music", mimeType = "audio/mp3")

        fakeMediaRepo.items.value = listOf(anime1, anime2, cameraVideo, musicTrack)

        viewModel.loadMedia("anime-1")
        runCurrent()

        // Queue must only contain videos from folder-anime
        val queue = mockEngine.queue.value
        assertThat(queue.map { it.id }).containsExactly("anime-1", "anime-2").inOrder()

        viewModel.playNext()
        runCurrent()
        assertThat(mockEngine.currentMedia.value?.id).isEqualTo("anime-2")
    }
    @Test
    fun loadMedia_fromHomeScreen_enqueuesAllVideosInSequence() = runTest(testDispatcher) {
        val vid1 = MediaItem(id = "vid-1", title = "Video 1", folderId = "folder-a", mimeType = "video/mp4")
        val vid2 = MediaItem(id = "vid-2", title = "Video 2", folderId = "folder-b", mimeType = "video/mp4")
        val vid3 = MediaItem(id = "vid-3", title = "Video 3", folderId = "folder-c", mimeType = "video/mp4")
        val musicTrack = MediaItem(id = "music-1", title = "Song", folderId = "folder-d", mimeType = "audio/mp3")

        fakeMediaRepo.items.value = listOf(vid1, vid2, vid3, musicTrack)

        viewModel.loadMedia("vid-2", fromHome = true)
        runCurrent()

        // Queue must contain all videos in sequence across different folders
        val queue = mockEngine.queue.value
        assertThat(queue.map { it.id }).containsExactly("vid-1", "vid-2", "vid-3").inOrder()
        assertThat(mockEngine.currentIndex.value).isEqualTo(1)

        // Next video plays vid-3
        viewModel.playNext()
        runCurrent()
        assertThat(mockEngine.currentMedia.value?.id).isEqualTo("vid-3")

        // Previous video plays back to vid-2
        viewModel.playPrevious()
        runCurrent()
        assertThat(mockEngine.currentMedia.value?.id).isEqualTo("vid-2")
    }

    @Test
    fun loadMedia_audioTrack_alwaysStartsAtZeroEvenWithSavedPosition() = runTest(testDispatcher) {
        val audioItem = MediaItem(id = "song-1", title = "Test Song", mimeType = "audio/mp3")
        val savedPosition = PlaybackPosition(mediaItemId = "song-1", positionMs = 45_000L, durationMs = 180_000L)

        fakeMediaRepo.items.value = listOf(audioItem)
        fakeMediaRepo.positions.value = mapOf("song-1" to savedPosition)

        viewModel.loadMedia("song-1")
        runCurrent()

        // Audio must always start at 0:00, ignoring saved position
        assertThat(mockEngine.position.value).isEqualTo(kotlin.time.Duration.ZERO)
        assertThat(viewModel.uiState.value.mediaItem).isEqualTo(audioItem)
    }

    @Test
    fun loadMedia_videoTrack_resumesFromSavedPosition() = runTest(testDispatcher) {
        val videoItem = MediaItem(id = "vid-1", title = "Test Video", mimeType = "video/mp4")
        val savedPosition = PlaybackPosition(mediaItemId = "vid-1", positionMs = 45_000L, durationMs = 180_000L)

        fakeMediaRepo.items.value = listOf(videoItem)
        fakeMediaRepo.positions.value = mapOf("vid-1" to savedPosition)

        viewModel.loadMedia("vid-1")
        runCurrent()

        // Video resumes from saved position
        assertThat(mockEngine.position.value).isEqualTo(45.seconds)
        assertThat(viewModel.uiState.value.mediaItem).isEqualTo(videoItem)
    }

    @Test
    fun toggleAudioMode_flipsForceAudioMode_andDetachesVideo() = runTest(testDispatcher) {
        assertThat(viewModel.uiState.value.forceAudioMode).isFalse()

        mockEngine.attachVideoOutput("dummy_surface")
        assertThat(mockEngine.attachedOutput).isEqualTo("dummy_surface")

        viewModel.toggleAudioMode()
        runCurrent()

        // Audio mode is enabled and video output is detached
        assertThat(viewModel.uiState.value.forceAudioMode).isTrue()
        assertThat(mockEngine.attachedOutput).isNull()

        // While in audio mode, attachVideoOutput is ignored
        viewModel.attachVideoOutput("new_surface")
        assertThat(mockEngine.attachedOutput).isNull()

        // Toggle back to video mode
        viewModel.toggleAudioMode()
        runCurrent()

        assertThat(viewModel.uiState.value.forceAudioMode).isFalse()

        // Video output can now be attached
        viewModel.attachVideoOutput("restored_surface")
        assertThat(mockEngine.attachedOutput).isEqualTo("restored_surface")
    }

    @Test
    fun setAudioMode_updatesForceAudioMode() = runTest(testDispatcher) {
        viewModel.setAudioMode(true)
        runCurrent()
        assertThat(viewModel.uiState.value.forceAudioMode).isTrue()

        viewModel.setAudioMode(false)
        runCurrent()
        assertThat(viewModel.uiState.value.forceAudioMode).isFalse()
    }

    @Test
    fun loadMedia_loadsLyricsFromOfflineStore() = runTest(testDispatcher) {
        val mockContext = io.mockk.mockk<android.content.Context>(relaxed = true)
        val tempDir = java.nio.file.Files.createTempDirectory("vm_lyrics_test").toFile()
        io.mockk.every { mockContext.filesDir } returns tempDir
        val offlineStore = org.lumio.media.subtitles.OfflineLyricsStore(
            context = mockContext,
            ioDispatcher = testDispatcher,
        ).apply {
            customDir = tempDir
        }

        val testItem = MediaItem(id = "offline-song-1", title = "Offline Anthem", mimeType = "audio/mp3")
        val cachedLyrics = org.lumio.core.model.media.Lyrics(
            lines = listOf(org.lumio.core.model.media.LyricLine(timestampMs = 3000L, text = "Singing offline")),
        )
        offlineStore.saveLyrics(testItem, cachedLyrics)
        fakeMediaRepo.items.value = listOf(testItem)

        val vmWithOffline = PlayerViewModel(
            playbackEngine = mockEngine,
            mediaRepository = fakeMediaRepo,
            userDataRepository = fakeUserDataRepo,
            offlineLyricsStore = offlineStore,
            savedStateHandle = savedStateHandle,
            ioDispatcher = testDispatcher,
        )

        vmWithOffline.loadMedia("offline-song-1")
        runCurrent()
        runCurrent()

        assertThat(vmWithOffline.uiState.value.lyrics).isEqualTo(cachedLyrics)
        assertThat(vmWithOffline.uiState.value.lyrics?.lines?.first()?.text).isEqualTo("Singing offline")

        tempDir.deleteRecursively()
        vmWithOffline.onCleared()
    }
}
