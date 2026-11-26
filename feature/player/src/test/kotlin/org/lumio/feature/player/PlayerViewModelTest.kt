package org.lumio.feature.player

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.lumio.feature.player.cast.CastPlaybackManager
import org.lumio.feature.player.cast.CastSessionEndEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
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
import kotlin.math.roundToInt
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.MockPlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import kotlin.time.Duration.Companion.milliseconds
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
    override suspend fun updateLastPlayed(mediaItemId: String, timestamp: Long) {}
    override suspend fun toggleFavorite(mediaItemId: String) {
        val current = favorites.value
        if (current.any { it.id == mediaItemId }) {
            favorites.value = current.filter { it.id != mediaItemId }
        } else {
            val item = items.value.firstOrNull { it.id == mediaItemId }
            if (item != null) favorites.value = current + item
        }
    }
    override suspend fun rescanMedia(force: Boolean) {}
    override suspend fun clearWatchHistory() { positions.value = emptyMap() }
    override suspend fun removeWatchHistoryItem(mediaItemId: String) { positions.value = positions.value - mediaItemId }
    override fun getPlaylists(): Flow<List<Playlist>> = flowOf(emptyList())
    override fun getPlaylist(id: String): Flow<Playlist?> = flowOf(null)
    override suspend fun createPlaylist(title: String, description: String?): String = "p1"
    override suspend fun createPlaylistWithMedia(title: String, mediaItemIds: List<String>, description: String?): String = "p1"
    override suspend fun renamePlaylist(id: String, newTitle: String) {}
    override suspend fun deletePlaylist(id: String) {}
    override suspend fun addMediaToPlaylist(playlistId: String, mediaItemId: String) {}
    override suspend fun addMediaListToPlaylist(playlistId: String, mediaItemIds: List<String>) {}
    override suspend fun removeMediaFromPlaylist(playlistId: String, mediaItemId: String) {}
    override suspend fun reorderPlaylistItems(playlistId: String, fromIndex: Int, toIndex: Int) {}
    override fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>> = flowOf(emptyList())
    override suspend fun deleteMediaItem(id: String) {
        items.value = items.value.filter { it.id != id }
    }
    override suspend fun deleteMediaItemFromDatabaseOnly(id: String) {
        items.value = items.value.filter { it.id != id }
    }
    override fun getTrashItems(): Flow<List<MediaItem>> = flowOf(emptyList())
    override suspend fun moveToTrash(mediaItemId: String) {}
    override suspend fun restoreFromTrash(mediaItemId: String) {}
    override suspend fun emptyTrash() {}
    override suspend fun purgeOldTrash(retentionDays: Int) {}
    override suspend fun auditStorage(): org.lumio.core.model.storage.StorageAuditResult =
        org.lumio.core.model.storage.StorageAuditResult()
    override suspend fun cleanGhosts() {}
    override fun searchMedia(query: String, limit: Int): Flow<List<MediaItem>> = flowOf(emptyList())
    override fun searchArtists(query: String, limit: Int): Flow<List<Pair<String, Int>>> = flowOf(emptyList())
    override fun searchAlbums(query: String, limit: Int): Flow<List<Triple<String, String?, Int>>> = flowOf(emptyList())
    override fun searchFolders(query: String, limit: Int): Flow<List<Folder>> = flowOf(emptyList())
    override fun searchPlaylists(query: String, limit: Int): Flow<List<Playlist>> = flowOf(emptyList())
    override fun searchMediaInFolder(folderId: String, query: String): Flow<List<MediaItem>> = flowOf(emptyList())
    override fun getRecentSearches(limit: Int): Flow<List<String>> = flowOf(emptyList())
    override suspend fun saveSearchQuery(query: String) {}
    override suspend fun deleteSearchQuery(query: String) {}
    override suspend fun clearSearchHistory() {}
}

private class FakeUserDataRepository : UserDataRepository {
    val prefs = MutableStateFlow(UserPreferences())
    override val userPreferences: Flow<UserPreferences> = prefs
    override suspend fun setTheme(theme: org.lumio.data.datastore.model.ThemeConfig) {}
    override suspend fun setDynamicColor(enabled: Boolean) {}
    override suspend fun setPlaybackSpeed(speed: Float) {}
    override suspend fun setDecoderPriority(priority: org.lumio.data.datastore.model.DecoderPriority) {}
    override suspend fun setStrictDecoding(enabled: Boolean) {}
    override suspend fun setDebugOverlayEnabled(enabled: Boolean) {}
    override suspend fun setCrashReportingOptIn(enabled: Boolean) {}
    override suspend fun setDoubleTapSeekSeconds(seconds: Int) {}
    override suspend fun setEdgeGesturesEnabled(enabled: Boolean) {}
    override suspend fun setBrightnessGestureEnabled(enabled: Boolean) {}
    override suspend fun setVolumeGestureEnabled(enabled: Boolean) {}
    override suspend fun setSeekGestureEnabled(enabled: Boolean) {}
    override suspend fun setSubtitleFontSize(sizeSp: Int) {
        prefs.value = prefs.value.copy(subtitles = prefs.value.subtitles.copy(fontSizeSp = sizeSp))
    }
    override suspend fun setSubtitleEncoding(encoding: String) {}
    override suspend fun setSubtitlePreferences(subtitles: org.lumio.data.datastore.model.SubtitlePreferences) {
        prefs.value = prefs.value.copy(subtitles = subtitles)
    }
    override suspend fun setVolumeBoostLimit(limit: Int) {}
    override suspend fun setDefaultAspectRatio(aspectRatio: String) {}
    override suspend fun setSleepTimerMinutes(minutes: Int) {}
    override suspend fun setWatchHistoryEnabled(enabled: Boolean) {}
    override suspend fun setDefaultAudioDelayMs(delayMs: Long) {}
    override suspend fun setAudioNormalization(enabled: Boolean) {}
    override suspend fun setOnboardingCompleted(completed: Boolean) {}
    override suspend fun setViewMode(viewMode: String) {}
    override suspend fun setFoldersDisplayMode(mode: String) {}
    override suspend fun setSortOrder(order: String) {}
    override suspend fun updateProfile(username: String, avatarId: String, customAvatarUri: String?) {}
    override suspend fun setCoverImageUri(uri: String?) {}
    override suspend fun setAvatarFrameId(frameId: String) {}
    override suspend fun setCustomAccentColor(hex: String?) {}
    override suspend fun setCustomFolderColor(hex: String?) {}
    override suspend fun addRecentStream(url: String) {}
    override suspend fun removeRecentStream(url: String) {}
    override suspend fun setCustomBackground(uri: String?, gradientPreset: String?, dimLevel: Float) {}
    override suspend fun setBackgroundDimLevel(dimLevel: Float) {}
    override suspend fun setBackgroundBlurRadius(radius: Float) {}
    override suspend fun setCardGlassmorphism(enabled: Boolean) {}
    override suspend fun setPureBlackOled(enabled: Boolean) {}
    override suspend fun setVibePreset(preset: String?) {}
    override suspend fun setThemePreset(preset: String?) {}
    override suspend fun setTimeDisplayMode(mode: org.lumio.data.datastore.model.TimeDisplayMode) {}
    override suspend fun setPlayerDockActions(actions: List<String>) {}
    override suspend fun setScrubberStyle(style: org.lumio.data.datastore.model.ScrubberStyle) {}
    override suspend fun setShowTechnicalBadges(enabled: Boolean) {}
    override suspend fun setSavedThemes(json: String) {}
    override suspend fun applyThemePreset(
        presetId: String,
        theme: org.lumio.data.datastore.model.ThemeConfig,
        pureBlackOled: Boolean,
        accentHex: String?,
        folderHex: String?,
        bgUri: String?,
        gradientPreset: String?,
        dim: Float,
        blur: Float,
        glass: Boolean,
        scrubberStyle: org.lumio.data.datastore.model.ScrubberStyle,
    ) {}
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
        // Resumes with 3-second smart context rewind (15s - 3s = 12s)
        assertThat(mockEngine.position.value).isEqualTo(12.seconds)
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
    fun setResizeMode_updatesUiStateAndIncrementsZoomResetTrigger() {
        val initialTrigger = viewModel.uiState.value.zoomResetTrigger
        viewModel.setResizeMode(VideoResizeMode.RATIO_16_9)
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.RATIO_16_9)
        assertThat(viewModel.uiState.value.zoomResetTrigger).isEqualTo(initialTrigger + 1L)

        // Setting same mode still increments zoomResetTrigger to ensure pinch-zoom is reset
        viewModel.setResizeMode(VideoResizeMode.RATIO_16_9)
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.RATIO_16_9)
        assertThat(viewModel.uiState.value.zoomResetTrigger).isEqualTo(initialTrigger + 2L)

        viewModel.setResizeMode(VideoResizeMode.CROP)
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.CROP)
        assertThat(viewModel.uiState.value.zoomResetTrigger).isEqualTo(initialTrigger + 3L)
    }

    @Test
    fun resetZoom_incrementsZoomResetTrigger() {
        val initialTrigger = viewModel.uiState.value.zoomResetTrigger
        viewModel.resetZoom()
        assertThat(viewModel.uiState.value.zoomResetTrigger).isEqualTo(initialTrigger + 1L)
    }

    @Test
    fun toggleRemainingTime_togglesFlagInUiState() {
        assertThat(viewModel.uiState.value.showRemainingTime).isFalse()
        viewModel.toggleRemainingTime()
        assertThat(viewModel.uiState.value.showRemainingTime).isTrue()
        viewModel.toggleRemainingTime()
        assertThat(viewModel.uiState.value.showRemainingTime).isFalse()
    }

    @Test
    fun cycleResizeMode_cyclesThroughAllModesSequentially() {
        val initialMode = viewModel.uiState.value.resizeMode
        assertThat(initialMode).isEqualTo(VideoResizeMode.FIT)

        viewModel.cycleResizeMode()
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.ORIGINAL)

        viewModel.cycleResizeMode()
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.CROP)

        viewModel.cycleResizeMode()
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.FILL)

        viewModel.cycleResizeMode()
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.RATIO_16_9)

        viewModel.cycleResizeMode()
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.RATIO_4_3)

        viewModel.cycleResizeMode()
        assertThat(viewModel.uiState.value.resizeMode).isEqualTo(VideoResizeMode.ORIGINAL)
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
    fun loadMedia_explicitQueue_spansFoldersInCallerOrder() = runTest(testDispatcher) {
        val first = MediaItem(id = "v-1", title = "One", folderId = "folder-solo", mimeType = "video/mp4")
        val second = MediaItem(id = "v-2", title = "Two", folderId = "folder-other", mimeType = "video/mp4")
        val third = MediaItem(id = "v-3", title = "Three", folderId = "folder-third", mimeType = "video/mp4")

        fakeMediaRepo.items.value = listOf(first, second, third)

        viewModel.loadMedia("v-1", queueIds = listOf("v-3", "v-1", "v-2"))
        runCurrent()

        // The caller's list wins over folder scoping, in the caller's order.
        assertThat(mockEngine.queue.value.map { it.id })
            .containsExactly("v-3", "v-1", "v-2")
            .inOrder()
        assertThat(mockEngine.currentIndex.value).isEqualTo(1)
    }

    @Test
    fun loadMedia_explicitQueueWithUnknownIds_fallsBackToFolderScoping() = runTest(testDispatcher) {
        val solo = MediaItem(id = "solo-1", title = "Only", folderId = "folder-solo", mimeType = "video/mp4")

        fakeMediaRepo.items.value = listOf(solo)

        viewModel.loadMedia("solo-1", queueIds = listOf("ghost-1", "ghost-2"))
        runCurrent()

        assertThat(mockEngine.queue.value.map { it.id }).containsExactly("solo-1")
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

        // Video resumes from saved position with 3-second smart context rewind (45s - 3s = 42s)
        assertThat(mockEngine.position.value).isEqualTo(42.seconds)
        assertThat(viewModel.uiState.value.mediaItem).isEqualTo(videoItem)
    }

    @Test
    fun loadMedia_videoTrack_startOver_startsAtZeroAndSuppressesPrompt() = runTest(testDispatcher) {
        val videoItem = MediaItem(id = "vid-startover", title = "Test Video", mimeType = "video/mp4")
        val savedPosition = PlaybackPosition(mediaItemId = "vid-startover", positionMs = 45_000L, durationMs = 180_000L)

        fakeMediaRepo.items.value = listOf(videoItem)
        fakeMediaRepo.positions.value = mapOf("vid-startover" to savedPosition)

        viewModel.loadMedia("vid-startover", startOver = true)
        runCurrent()

        // Video starts at 0 instead of resuming from saved position
        assertThat(mockEngine.position.value).isEqualTo(0.seconds)
        assertThat(viewModel.uiState.value.resumePromptPositionMs).isNull()
    }

    @Test
    fun loadMedia_videoTrack_suppressResumePrompt_resumesWithoutPrompt() = runTest(testDispatcher) {
        val videoItem = MediaItem(id = "vid-resume", title = "Test Video", mimeType = "video/mp4")
        val savedPosition = PlaybackPosition(mediaItemId = "vid-resume", positionMs = 45_000L, durationMs = 180_000L)

        fakeMediaRepo.items.value = listOf(videoItem)
        fakeMediaRepo.positions.value = mapOf("vid-resume" to savedPosition)

        viewModel.loadMedia("vid-resume", suppressResumePrompt = true)
        runCurrent()

        // Video resumes from saved position with 3-second context rewind (45s - 3s = 42s), prompt is suppressed
        assertThat(mockEngine.position.value).isEqualTo(42.seconds)
        assertThat(viewModel.uiState.value.resumePromptPositionMs).isNull()
    }

    @Test
    fun loadMedia_activeQueueItem_resumesFromSavedPosition() = runTest(testDispatcher) {
        val videoItem1 = MediaItem(id = "vid-q1", title = "Video 1", mimeType = "video/mp4")
        val videoItem2 = MediaItem(id = "vid-q2", title = "Video 2", mimeType = "video/mp4")
        val savedPosition2 = PlaybackPosition(mediaItemId = "vid-q2", positionMs = 50_000L, durationMs = 200_000L)

        fakeMediaRepo.items.value = listOf(videoItem1, videoItem2)
        fakeMediaRepo.positions.value = mapOf("vid-q2" to savedPosition2)

        // Seed mock engine active queue
        mockEngine.mutableQueue.value = listOf(videoItem1, videoItem2)

        // Load videoItem2 which already exists within active queue
        viewModel.loadMedia("vid-q2")
        runCurrent()

        // Must resume from saved position with 3-second context rewind (50s - 3s = 47s)
        assertThat(mockEngine.position.value).isEqualTo(47.seconds)
        assertThat(viewModel.uiState.value.mediaItem).isEqualTo(videoItem2)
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
    fun loadMedia_videoItem_resetsForceAudioModeToFalse() = runTest(testDispatcher) {
        viewModel.setAudioMode(true)
        runCurrent()
        assertThat(viewModel.uiState.value.forceAudioMode).isTrue()

        val videoItem = MediaItem(id = "vid-reset", title = "Reset Video", mimeType = "video/mp4")
        fakeMediaRepo.items.value = listOf(videoItem)

        viewModel.loadMedia("vid-reset")
        runCurrent()

        assertThat(viewModel.uiState.value.forceAudioMode).isFalse()
        assertThat(viewModel.uiState.value.mediaItem).isEqualTo(videoItem)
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

    @Test
    fun selectSubtitleTrack_embeddedTrack_selectsTrackInEngineAndUiState() = runTest(testDispatcher) {
        val embeddedTrack = org.lumio.core.model.playback.TrackInfo(
            id = "sub_en",
            type = org.lumio.core.model.playback.TrackType.SUBTITLE,
            label = "English",
            language = "eng",
            codec = "application/x-subrip",
        )
        mockEngine.mutableTracks.value = org.lumio.media.playback.api.TracksState(
            subtitleTracks = listOf(embeddedTrack),
        )
        runCurrent()

        viewModel.selectSubtitleTrack("sub_en")
        runCurrent()

        assertThat(viewModel.uiState.value.tracksState.selectedSubtitleTrackId).isEqualTo("sub_en")
        assertThat(viewModel.uiState.value.isExternalSubtitleActive).isFalse()
        assertThat(mockEngine.mutableTracks.value.selectedSubtitleTrackId).isEqualTo("sub_en")
    }

    @Test
    fun selectSubtitleTrack_off_clearsSubtitleTrack() = runTest(testDispatcher) {
        viewModel.selectSubtitleTrack("off")
        runCurrent()

        assertThat(viewModel.uiState.value.tracksState.selectedSubtitleTrackId).isNull()
        assertThat(viewModel.uiState.value.isExternalSubtitleActive).isFalse()
        assertThat(mockEngine.mutableTracks.value.selectedSubtitleTrackId).isNull()
    }

    @Test
    fun subtitleDelay_adjustsAndResetsProperly() = runTest(testDispatcher) {
        viewModel.setSubtitleDelay(500L)
        runCurrent()
        assertThat(viewModel.uiState.value.subtitleDelayMs).isEqualTo(500L)
        assertThat(mockEngine.subtitleDelayMs).isEqualTo(500L)

        viewModel.adjustSubtitleDelay(100L)
        runCurrent()
        assertThat(viewModel.uiState.value.subtitleDelayMs).isEqualTo(600L)
        assertThat(mockEngine.subtitleDelayMs).isEqualTo(600L)

        viewModel.resetSubtitleDelay()
        runCurrent()
        assertThat(viewModel.uiState.value.subtitleDelayMs).isEqualTo(0L)
        assertThat(mockEngine.subtitleDelayMs).isEqualTo(0L)
    }

    @Test
    fun audioDelay_adjustsAndResetsProperly() = runTest(testDispatcher) {
        viewModel.setAudioDelay(200L)
        runCurrent()
        assertThat(viewModel.uiState.value.audioDelayMs).isEqualTo(200L)
        assertThat(mockEngine.audioDelayMs).isEqualTo(200L)

        viewModel.adjustAudioDelay(-50L)
        runCurrent()
        assertThat(viewModel.uiState.value.audioDelayMs).isEqualTo(150L)
        assertThat(mockEngine.audioDelayMs).isEqualTo(150L)

        viewModel.resetAudioDelay()
        runCurrent()
        assertThat(viewModel.uiState.value.audioDelayMs).isEqualTo(0L)
        assertThat(mockEngine.audioDelayMs).isEqualTo(0L)
    }

    @Test
    fun subtitleSpeed_updatesUiStateWithinBounds() = runTest(testDispatcher) {
        viewModel.setSubtitleSpeed(1.25f)
        runCurrent()
        assertThat(viewModel.uiState.value.subtitleSpeed).isEqualTo(1.25f)

        viewModel.setSubtitleSpeed(3.0f)
        runCurrent()
        assertThat(viewModel.uiState.value.subtitleSpeed).isEqualTo(2.0f)
    }

    @Test
    fun abRepeat_cyclesPointsAndLoopsProperly() = runTest(testDispatcher) {
        mockEngine.seekTo(10_000.milliseconds)
        runCurrent()

        // First toggle sets A
        viewModel.toggleABRepeat()
        runCurrent()
        assertThat(viewModel.uiState.value.abRepeatStart).isEqualTo(10_000.milliseconds)
        assertThat(viewModel.uiState.value.abRepeatEnd).isNull()

        // Advance position and second toggle sets B
        mockEngine.seekTo(25_000.milliseconds)
        runCurrent()
        viewModel.toggleABRepeat()
        runCurrent()
        assertThat(viewModel.uiState.value.abRepeatStart).isEqualTo(10_000.milliseconds)
        assertThat(viewModel.uiState.value.abRepeatEnd).isEqualTo(25_000.milliseconds)

        // Third toggle clears A-B
        viewModel.toggleABRepeat()
        runCurrent()
        assertThat(viewModel.uiState.value.abRepeatStart).isNull()
        assertThat(viewModel.uiState.value.abRepeatEnd).isNull()
    }

    @Test
    fun subtitleCustomization_updatesStateAndPersistsToRepository() = runTest(testDispatcher) {
        viewModel.setSubtitleFontSize(24)
        viewModel.setSubtitleScale(1.2f)
        viewModel.setSubtitleColor(org.lumio.feature.player.model.SubtitleColor.YELLOW)
        viewModel.setSubtitleOpacity(0.75f)
        viewModel.setSubtitleBackground(org.lumio.feature.player.model.SubtitleBackground.OPAQUE)
        viewModel.setSubtitleEdgeType(org.lumio.feature.player.model.SubtitleEdgeType.SHADOW)
        viewModel.setSubtitleHorizontalAlignment(org.lumio.feature.player.model.SubtitleHorizontalAlignment.RIGHT)
        viewModel.setSubtitleVerticalPlacement(org.lumio.feature.player.model.SubtitleVerticalPlacement.TOP)
        viewModel.setSubtitleVerticalOffset(30)
        runCurrent()

        val style = viewModel.uiState.value.subtitleStyle
        assertThat(style.fontSizeSp).isEqualTo(24)
        assertThat(style.scale).isEqualTo(1.2f)
        assertThat(style.color).isEqualTo(org.lumio.feature.player.model.SubtitleColor.YELLOW)
        assertThat(style.opacity).isEqualTo(0.75f)
        assertThat(style.background).isEqualTo(org.lumio.feature.player.model.SubtitleBackground.OPAQUE)
        assertThat(style.edgeType).isEqualTo(org.lumio.feature.player.model.SubtitleEdgeType.SHADOW)
        assertThat(style.horizontalAlignment).isEqualTo(org.lumio.feature.player.model.SubtitleHorizontalAlignment.RIGHT)
        assertThat(style.verticalPlacement).isEqualTo(org.lumio.feature.player.model.SubtitleVerticalPlacement.TOP)
        assertThat(style.verticalOffsetPercent).isEqualTo(30)

        val persisted = fakeUserDataRepo.prefs.value.subtitles
        assertThat(persisted.fontSizeSp).isEqualTo(24)
        assertThat(persisted.scale).isEqualTo(1.2f)
        assertThat(persisted.fontColorHex).isEqualTo(org.lumio.feature.player.model.SubtitleColor.YELLOW.colorHex)
        assertThat(persisted.opacity).isEqualTo(0.75f)
        assertThat(persisted.backgroundType).isEqualTo("Opaque")
        assertThat(persisted.edgeType).isEqualTo("Shadow")
        assertThat(persisted.horizontalAlignment).isEqualTo("Right")
        assertThat(persisted.verticalPlacement).isEqualTo("Top")
        assertThat(persisted.verticalOffsetPercent).isEqualTo(30)
    }

    @Test
    fun loadExternalSubtitle_parsesAndSynchronizesCues() = runTest(testDispatcher) {
        val srtData = """
            1
            00:00:01,000 --> 00:00:03,000
            First subtitle cue

            2
            00:00:05,000 --> 00:00:08,000
            Second subtitle cue
        """.trimIndent()

        val mockContext = io.mockk.mockk<android.content.Context>(relaxed = true)
        val mockUri = io.mockk.mockk<android.net.Uri>()
        io.mockk.every { mockUri.scheme } returns "file"
        io.mockk.every { mockUri.lastPathSegment } returns "test_sub.srt"
        io.mockk.every { mockUri.toString() } returns "file:///sdcard/test_sub.srt"
        io.mockk.every { mockContext.contentResolver.openInputStream(mockUri) } answers {
            java.io.ByteArrayInputStream(srtData.toByteArray())
        }

        viewModel.loadExternalSubtitle(mockContext, mockUri)
        runCurrent()

        // Track is activated
        assertThat(viewModel.uiState.value.isExternalSubtitleActive).isTrue()
        assertThat(viewModel.uiState.value.activeExternalSubtitleName).isEqualTo("test_sub.srt")

        // Seek to 2 seconds: First cue is active
        viewModel.seekTo(2.seconds)
        runCurrent()
        assertThat(viewModel.uiState.value.activeSubtitleCueText).isEqualTo("First subtitle cue")

        // Seek to 4 seconds: In-between cues, active cue is null
        viewModel.seekTo(4.seconds)
        runCurrent()
        assertThat(viewModel.uiState.value.activeSubtitleCueText).isNull()

        // Adjust delay by +2000ms (+2s). Effective time at 4s becomes 4s - 2s = 2s -> First cue is active!
        viewModel.setSubtitleDelay(2000L)
        runCurrent()
        assertThat(viewModel.uiState.value.activeSubtitleCueText).isEqualTo("First subtitle cue")

        // Reset delay: at 4s without delay, cue is null again
        viewModel.resetSubtitleDelay()
        runCurrent()
        assertThat(viewModel.uiState.value.activeSubtitleCueText).isNull()

        // Seek to 6 seconds: Second cue is active
        viewModel.seekTo(6.seconds)
        runCurrent()
        assertThat(viewModel.uiState.value.activeSubtitleCueText).isEqualTo("Second subtitle cue")

        // Switch to "off": cues cleared
        viewModel.selectSubtitleTrack("off")
        runCurrent()
        assertThat(viewModel.uiState.value.isExternalSubtitleActive).isFalse()
        assertThat(viewModel.uiState.value.activeSubtitleCueText).isNull()
    }

    @Test
    fun trackTransition_clearsExternalSubtitlesAndEmbeddedCues() = runTest(testDispatcher) {
        val video1 = MediaItem(id = "v1", title = "Video 1", uri = "file:///video1.mp4", durationMs = 120_000L)
        val video2 = MediaItem(id = "v2", title = "Video 2", uri = "file:///video2.mp4", durationMs = 120_000L)
        fakeMediaRepo.items.value = listOf(video1, video2)

        viewModel.loadMedia("v1")
        runCurrent()
        advanceUntilIdle()

        val srtData = """
            1
            00:00:01,000 --> 00:00:03,000
            Track 1 Subtitle
        """.trimIndent()

        val mockContext = io.mockk.mockk<android.content.Context>(relaxed = true)
        val mockUri = io.mockk.mockk<android.net.Uri>()
        io.mockk.every { mockUri.scheme } returns "file"
        io.mockk.every { mockUri.lastPathSegment } returns "video1_sub.srt"
        io.mockk.every { mockUri.toString() } returns "file:///sdcard/video1_sub.srt"
        io.mockk.every { mockContext.contentResolver.openInputStream(mockUri) } answers {
            java.io.ByteArrayInputStream(srtData.toByteArray())
        }

        viewModel.loadExternalSubtitle(mockContext, mockUri)
        runCurrent()

        assertThat(viewModel.uiState.value.isExternalSubtitleActive).isTrue()
        assertThat(viewModel.uiState.value.activeExternalSubtitleName).isEqualTo("video1_sub.srt")

        // Simulate auto-advance / track transition via playback engine
        mockEngine.mutableCurrentMedia.value = video2
        runCurrent()

        // External subtitle state must be wiped clean for video 2
        assertThat(viewModel.uiState.value.isExternalSubtitleActive).isFalse()
        assertThat(viewModel.uiState.value.activeExternalSubtitleUri).isNull()
        assertThat(viewModel.uiState.value.activeExternalSubtitleName).isNull()
        assertThat(viewModel.uiState.value.activeSubtitleCueText).isNull()
        assertThat(viewModel.uiState.value.tracksState.selectedSubtitleTrackId).isNull()
    }

    @Test
    fun stopVideo_synchronouslyStopsEngineAndClearsMediaItem() = runTest(testDispatcher) {
        val testVideo = MediaItem(id = "v1", title = "Test Video", uri = "file:///test.mp4", durationMs = 120_000L)
        fakeMediaRepo.items.value = listOf(testVideo)

        viewModel.loadMedia("v1")
        runCurrent()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.mediaItem).isNotNull()

        viewModel.stopVideo()
        runCurrent()

        // Synchronously stopped and cleared media item and error from UI state
        assertThat(viewModel.uiState.value.mediaItem).isNull()
        assertThat(viewModel.uiState.value.error).isNull()
    }

    @Test
    fun loadMedia_clearsPreviousErrors() = runTest(testDispatcher) {
        val testVideo = MediaItem(id = "v2", title = "Test Video 2", uri = "file:///test2.mp4", durationMs = 60_000L)
        fakeMediaRepo.items.value = listOf(testVideo)

        // Inject an error
        mockEngine.simulateError(org.lumio.core.model.playback.PlaybackError.Unknown("Temporary error"))
        runCurrent()
        assertThat(viewModel.uiState.value.error).isNotNull()

        // Load media should clear error immediately
        viewModel.loadMedia("v2")
        runCurrent()
        assertThat(viewModel.uiState.value.error).isNull()
    }

    @Test
    fun hardwareVolumeKey_updatesVolumeAndSchedulesDismiss() = runTest(testDispatcher) {
        viewModel.onVolumeChanged(0.5f)
        runCurrent()
        assertThat(viewModel.uiState.value.currentVolume).isEqualTo(0.5f)

        // Step up by 0.05f
        viewModel.onHardwareVolumeKey(0.05f)
        runCurrent()
        assertThat(viewModel.uiState.value.volumePercent).isEqualTo(0.55f)
        assertThat(viewModel.uiState.value.currentVolume).isEqualTo(0.55f)

        // Advance debounce timer less than 1500ms
        testScheduler.advanceTimeBy(1000)
        runCurrent()
        assertThat(viewModel.uiState.value.volumePercent).isEqualTo(0.55f)

        // Advance remainder of debounce timer
        testScheduler.advanceTimeBy(600)
        runCurrent()
        // volumePercent auto-dismissed back to null
        assertThat(viewModel.uiState.value.volumePercent).isNull()
        // currentVolume persists at 0.55f
        assertThat(viewModel.uiState.value.currentVolume).isEqualTo(0.55f)
    }

    @Test
    fun hardwareVolumeKey_clampsAtZeroAndBoostLimit() = runTest(testDispatcher) {
        viewModel.onVolumeChanged(0.02f)
        runCurrent()

        // Step down past zero
        viewModel.onHardwareVolumeKey(-0.05f)
        runCurrent()
        assertThat(viewModel.uiState.value.volumePercent).isEqualTo(0f)
        assertThat(viewModel.uiState.value.currentVolume).isEqualTo(0f)

        // Step up to boost ceiling (default volumeBoostLimit = 200 -> 2.0f)
        viewModel.onVolumeChanged(1.98f)
        runCurrent()

        viewModel.onHardwareVolumeKey(0.05f)
        runCurrent()
        assertThat(viewModel.uiState.value.volumePercent).isEqualTo(2.0f)
        assertThat(viewModel.uiState.value.currentVolume).isEqualTo(2.0f)
    }

    @Test
    fun activeSyncMode_adjustsAndResetsProperly() = runTest(testDispatcher) {
        assertThat(viewModel.uiState.value.activeSyncMode).isNull()
        assertThat(viewModel.uiState.value.audioDelayMs).isEqualTo(0L)
        assertThat(viewModel.uiState.value.subtitleDelayMs).isEqualTo(0L)

        // Switch to Audio sync
        viewModel.setActiveSyncMode(SyncAdjustmentMode.AUDIO)
        runCurrent()
        assertThat(viewModel.uiState.value.activeSyncMode).isEqualTo(SyncAdjustmentMode.AUDIO)

        // Adjust audio sync
        viewModel.adjustActiveSync(50L)
        runCurrent()
        assertThat(viewModel.uiState.value.audioDelayMs).isEqualTo(50L)

        viewModel.adjustActiveSync(-10L)
        runCurrent()
        assertThat(viewModel.uiState.value.audioDelayMs).isEqualTo(40L)

        // Reset audio sync
        viewModel.resetActiveSync()
        runCurrent()
        assertThat(viewModel.uiState.value.audioDelayMs).isEqualTo(0L)

        // Switch to Subtitle sync
        viewModel.setActiveSyncMode(SyncAdjustmentMode.SUBTITLE)
        runCurrent()
        assertThat(viewModel.uiState.value.activeSyncMode).isEqualTo(SyncAdjustmentMode.SUBTITLE)

        // Adjust subtitle sync
        viewModel.adjustActiveSync(100L)
        runCurrent()
        assertThat(viewModel.uiState.value.subtitleDelayMs).isEqualTo(100L)

        // Reset subtitle sync
        viewModel.resetActiveSync()
        runCurrent()
        assertThat(viewModel.uiState.value.subtitleDelayMs).isEqualTo(0L)

        // Close sync HUD
        viewModel.setActiveSyncMode(null)
        runCurrent()
        assertThat(viewModel.uiState.value.activeSyncMode).isNull()
    }

    @Test
    fun castPlayback_delegatesTransportAndHandlesSession() = runTest(testDispatcher) {
        val mockCastManager = mockk<CastPlaybackManager>(relaxed = true)
        val isCastConnectedFlow = MutableStateFlow(true)
        val isRemotePlayingFlow = MutableStateFlow(true)
        val remotePositionFlow = MutableStateFlow(0L)
        val remoteDurationFlow = MutableStateFlow(120_000L)
        val castDeviceFlow = MutableStateFlow<String?>("Living Room TV")
        val castErrorFlow = MutableSharedFlow<CastSessionEndEvent>()

        every { mockCastManager.isCastConnected } returns isCastConnectedFlow
        every { mockCastManager.currentMediaItem } returns MutableStateFlow(null)
        every { mockCastManager.isRemotePlaying } returns isRemotePlayingFlow
        every { mockCastManager.remotePositionMs } returns remotePositionFlow
        every { mockCastManager.remoteDurationMs } returns remoteDurationFlow
        every { mockCastManager.castDeviceName } returns castDeviceFlow
        every { mockCastManager.castErrorEvent } returns castErrorFlow
        every { mockCastManager.isRemoteBuffering } returns MutableStateFlow(false)
        every { mockCastManager.remoteVolume } returns MutableStateFlow(1f)
        every { mockCastManager.checkCodecSupport(any()) } returns CastPlaybackManager.CodecSupportResult.Supported
        every { mockCastManager.startCasting(any(), any(), any()) } returns true

        val vm = PlayerViewModel(
            playbackEngine = mockEngine,
            mediaRepository = fakeMediaRepo,
            userDataRepository = fakeUserDataRepo,
            castPlaybackManager = mockCastManager,
            savedStateHandle = savedStateHandle,
            ioDispatcher = testDispatcher,
        )
        runCurrent()

        assertThat(vm.uiState.value.isCastConnected).isTrue()
        assertThat(vm.uiState.value.castDeviceName).isEqualTo("Living Room TV")

        // Load media
        val item = MediaItem(id = "cast_test", title = "Cast Movie", uri = "file:///movie.mp4", durationMs = 120_000L)
        fakeMediaRepo.items.value = listOf(item)
        vm.loadMedia("cast_test")
        runCurrent()

        // Start casting
        vm.startCastingCurrentMedia()
        runCurrent()

        assertThat(vm.uiState.value.isCastingMedia).isTrue()
        verify { mockCastManager.startCasting(item, any(), any()) }

        // Transport controls delegate to cast manager
        // Casting started with wasPlaying=true, so toggling pauses remote playback
        vm.togglePlayPause()
        runCurrent()
        verify { mockCastManager.pause() }

        // Updating remote status to paused enables toggle to play
        isRemotePlayingFlow.value = false
        runCurrent()
        vm.togglePlayPause()
        runCurrent()
        verify { mockCastManager.play() }

        vm.seekTo(45.seconds)
        runCurrent()
        verify { mockCastManager.seekTo(45_000L) }

        // Remote playback status updates UI
        isRemotePlayingFlow.value = true
        remotePositionFlow.value = 50_000L
        runCurrent()
        assertThat(vm.uiState.value.isPlaying).isTrue()
        assertThat(vm.uiState.value.currentPosition.inWholeMilliseconds).isEqualTo(50_000L)

        // Save position while casting should record remote position
        vm.saveCurrentPositionImmediately().join()
        assertThat(fakeMediaRepo.positions.value["cast_test"]?.positionMs).isEqualTo(50_000L)

        // Stop casting
        vm.stopCasting()
        runCurrent()
        assertThat(vm.uiState.value.isCastingMedia).isFalse()
        verify { mockCastManager.stopCasting() }
    }

    @Test
    fun castPlayback_autoStartsCastingWhenDeviceConnectsDuringPlayback() = runTest(testDispatcher) {
        val mockCastManager = mockk<CastPlaybackManager>(relaxed = true)
        val isCastConnectedFlow = MutableStateFlow(false)
        val isRemotePlayingFlow = MutableStateFlow(false)
        val remotePositionFlow = MutableStateFlow(0L)
        val remoteDurationFlow = MutableStateFlow(120_000L)
        val castDeviceFlow = MutableStateFlow<String?>(null)
        val castErrorFlow = MutableSharedFlow<CastSessionEndEvent>()

        every { mockCastManager.isCastConnected } returns isCastConnectedFlow
        every { mockCastManager.currentMediaItem } returns MutableStateFlow(null)
        every { mockCastManager.isRemotePlaying } returns isRemotePlayingFlow
        every { mockCastManager.remotePositionMs } returns remotePositionFlow
        every { mockCastManager.remoteDurationMs } returns remoteDurationFlow
        every { mockCastManager.castDeviceName } returns castDeviceFlow
        every { mockCastManager.castErrorEvent } returns castErrorFlow
        every { mockCastManager.isRemoteBuffering } returns MutableStateFlow(false)
        every { mockCastManager.remoteVolume } returns MutableStateFlow(1f)
        every { mockCastManager.checkCodecSupport(any()) } returns CastPlaybackManager.CodecSupportResult.Supported
        every { mockCastManager.startCasting(any(), any(), any()) } returns true

        val vm = PlayerViewModel(
            playbackEngine = mockEngine,
            mediaRepository = fakeMediaRepo,
            userDataRepository = fakeUserDataRepo,
            castPlaybackManager = mockCastManager,
            savedStateHandle = savedStateHandle,
            ioDispatcher = testDispatcher,
        )
        runCurrent()
        assertThat(vm.uiState.value.isCastConnected).isFalse()

        // Load media
        val item = MediaItem(id = "cast_auto", title = "Cast Movie Auto", uri = "file:///auto.mp4", durationMs = 120_000L)
        fakeMediaRepo.items.value = listOf(item)
        vm.loadMedia("cast_auto")
        runCurrent()

        // Device connects while media is loaded
        castDeviceFlow.value = "Samsung QLED TV"
        isCastConnectedFlow.value = true
        runCurrent()

        assertThat(vm.uiState.value.isCastConnected).isTrue()
        assertThat(vm.uiState.value.isCastingMedia).isTrue()
        verify { mockCastManager.startCasting(item, any(), any()) }
    }

    @Test
    fun setDecoderPriority_optimisticallyUpdatesDecoderPriorityAndActiveDecoder() = runTest {
        viewModel.setDecoderPriority(org.lumio.core.model.playback.DecoderPriority.SOFTWARE)
        assertThat(viewModel.uiState.value.decoderPriority).isEqualTo(org.lumio.core.model.playback.DecoderPriority.SOFTWARE)
        assertThat(viewModel.uiState.value.activeDecoder?.stage).isEqualTo(org.lumio.core.model.playback.DecoderPriority.SOFTWARE)
        assertThat(viewModel.uiState.value.activeDecoder?.name).isEqualTo("ffmpeg")

        viewModel.setDecoderPriority(org.lumio.core.model.playback.DecoderPriority.HARDWARE)
        assertThat(viewModel.uiState.value.decoderPriority).isEqualTo(org.lumio.core.model.playback.DecoderPriority.HARDWARE)
        assertThat(viewModel.uiState.value.activeDecoder?.stage).isEqualTo(org.lumio.core.model.playback.DecoderPriority.HARDWARE)
        assertThat(viewModel.uiState.value.activeDecoder?.name).isEqualTo("mediacodec")

        viewModel.setDecoderPriority(org.lumio.core.model.playback.DecoderPriority.AUTO)
        assertThat(viewModel.uiState.value.decoderPriority).isEqualTo(org.lumio.core.model.playback.DecoderPriority.AUTO)
        assertThat(viewModel.uiState.value.activeDecoder?.stage).isEqualTo(org.lumio.core.model.playback.DecoderPriority.HARDWARE)
        assertThat(viewModel.uiState.value.activeDecoder?.name).isEqualTo("mediacodec")
    }

    @Test
    fun cycleDecoderPriority_togglesBetweenAutoAndSoftware() = runTest {
        viewModel.setDecoderPriority(org.lumio.core.model.playback.DecoderPriority.AUTO)
        viewModel.cycleDecoderPriority()
        assertThat(viewModel.uiState.value.decoderPriority).isEqualTo(org.lumio.core.model.playback.DecoderPriority.SOFTWARE)
        assertThat(viewModel.uiState.value.hudMessage).isEqualTo("Switched to Software Decoder")

        viewModel.cycleDecoderPriority()
        assertThat(viewModel.uiState.value.decoderPriority).isEqualTo(org.lumio.core.model.playback.DecoderPriority.AUTO)
        assertThat(viewModel.uiState.value.hudMessage).isEqualTo("Auto (Hardware)")
    }

    @Test
    fun initialBrightness_defaultsToNull_avoidingSystemBrightnessHijack() = runTest {
        assertThat(viewModel.uiState.value.currentBrightness).isNull()
        viewModel.onBrightnessChanged(0.7f)
        assertThat(viewModel.uiState.value.currentBrightness).isEqualTo(0.7f)
        assertThat(viewModel.uiState.value.brightnessPercent).isEqualTo(0.7f)

        // Dismiss brightness HUD after drag release
        viewModel.onBrightnessChanged(null)
        assertThat(viewModel.uiState.value.brightnessPercent).isNull()
        assertThat(viewModel.uiState.value.currentBrightness).isEqualTo(0.7f)
    }

    @Test
    fun controlsHide_doesNotHideControlsWhileSeeking() = runTest(testDispatcher) {
        assertThat(viewModel.uiState.value.isControlsVisible).isTrue()

        // Engine starts playing, which triggers scheduleControlsHide()
        mockEngine.mutableState.value = PlaybackState.Ready(isPlaying = true)
        runCurrent()

        // User starts dragging seekbar
        viewModel.onSeekPreview(10.seconds, liveFrame = true)
        assertThat(viewModel.uiState.value.seekPreviewPosition).isEqualTo(10.seconds)

        // Advance past controls timeout (4000ms)
        testScheduler.advanceTimeBy(5000L)
        runCurrent()

        // Controls must remain visible because seeking is active
        assertThat(viewModel.uiState.value.isControlsVisible).isTrue()

        // User releases seekbar
        viewModel.onSeekPreview(null)
        viewModel.resetControlsHideTimer()
        testScheduler.advanceTimeBy(5000L)
        runCurrent()

        // Controls now hide
        assertThat(viewModel.uiState.value.isControlsVisible).isFalse()
    }

    @Test
    fun nightMode_subZeroBrightness_clearedWhenNullProvided() = runTest {
        // Toggle night mode on
        viewModel.onBrightnessChanged(-0.25f)
        assertThat(viewModel.uiState.value.currentBrightness).isEqualTo(-0.25f)
        assertThat(viewModel.uiState.value.brightnessPercent).isEqualTo(-0.25f)

        // Toggle night mode off by passing null
        viewModel.onBrightnessChanged(null)
        assertThat(viewModel.uiState.value.currentBrightness).isNull()
        assertThat(viewModel.uiState.value.brightnessPercent).isNull()
    }

    @Test
    fun sheet_showAndDismiss_updatesActiveSheetState() = runTest {
        viewModel.showSheet(ActiveSheet.SPEED)
        assertThat(viewModel.uiState.value.activeSheet).isEqualTo(ActiveSheet.SPEED)

        viewModel.dismissSheet()
        assertThat(viewModel.uiState.value.activeSheet).isEqualTo(ActiveSheet.NONE)
    }

    @Test
    fun abRepeat_cycleAndClear_controlsMarkers() = runTest {
        mockEngine.mutablePosition.value = 15.seconds
        viewModel.toggleABRepeat()
        assertThat(viewModel.uiState.value.abRepeatStart).isEqualTo(15.seconds)
        assertThat(viewModel.uiState.value.abRepeatEnd).isNull()

        mockEngine.mutablePosition.value = 45.seconds
        viewModel.toggleABRepeat()
        assertThat(viewModel.uiState.value.abRepeatStart).isEqualTo(15.seconds)
        assertThat(viewModel.uiState.value.abRepeatEnd).isEqualTo(45.seconds)

        viewModel.clearABRepeat()
        assertThat(viewModel.uiState.value.abRepeatStart).isNull()
        assertThat(viewModel.uiState.value.abRepeatEnd).isNull()
    }

    @Test
    fun speed_stepperAdjustment_updatesSpeed() = runTest {
        viewModel.setSpeed(1.25f)
        assertThat(viewModel.uiState.value.playbackSpeed).isEqualTo(1.25f)

        // Step up
        val stepUp = (((1.25f + 0.05f) * 20).roundToInt() / 20f).coerceIn(0.25f, 4.0f)
        viewModel.setSpeed(stepUp)
        assertThat(viewModel.uiState.value.playbackSpeed).isEqualTo(1.30f)

        // Step down
        val stepDown = (((1.30f - 0.05f) * 20).roundToInt() / 20f).coerceIn(0.25f, 4.0f)
        viewModel.setSpeed(stepDown)
        assertThat(viewModel.uiState.value.playbackSpeed).isEqualTo(1.25f)
    }

    @Test
    fun castPlayback_syncsAudioStartedOutsideLoadMediaWhenCastConnects() = runTest(testDispatcher) {
        val mockCastManager = mockk<CastPlaybackManager>(relaxed = true)
        val isCastConnectedFlow = MutableStateFlow(false)
        val currentMediaItemFlow = MutableStateFlow<MediaItem?>(null)
        val isRemotePlayingFlow = MutableStateFlow(false)
        val remotePositionFlow = MutableStateFlow(0L)
        val remoteDurationFlow = MutableStateFlow(180_000L)
        val castDeviceFlow = MutableStateFlow<String?>(null)
        val castErrorFlow = MutableSharedFlow<CastSessionEndEvent>()

        every { mockCastManager.isCastConnected } returns isCastConnectedFlow
        every { mockCastManager.currentMediaItem } returns currentMediaItemFlow
        every { mockCastManager.isRemotePlaying } returns isRemotePlayingFlow
        every { mockCastManager.remotePositionMs } returns remotePositionFlow
        every { mockCastManager.remoteDurationMs } returns remoteDurationFlow
        every { mockCastManager.castDeviceName } returns castDeviceFlow
        every { mockCastManager.castErrorEvent } returns castErrorFlow
        every { mockCastManager.isRemoteBuffering } returns MutableStateFlow(false)
        every { mockCastManager.remoteVolume } returns MutableStateFlow(1f)
        every { mockCastManager.checkCodecSupport(any()) } returns CastPlaybackManager.CodecSupportResult.Supported
        every { mockCastManager.startCasting(any(), any(), any()) } returns true

        val vm = PlayerViewModel(
            playbackEngine = mockEngine,
            mediaRepository = fakeMediaRepo,
            userDataRepository = fakeUserDataRepo,
            castPlaybackManager = mockCastManager,
            savedStateHandle = savedStateHandle,
            ioDispatcher = testDispatcher,
        )
        runCurrent()

        val audioItem = MediaItem(
            id = "audio_ext_1",
            title = "External Audio Track",
            uri = "file:///music/track.mp3",
            mimeType = "audio/mpeg",
            durationMs = 180_000L,
        )
        // Simulate playback started outside PlayerViewModel.loadMedia()
        mockEngine.load(audioItem, listOf(audioItem))
        mockEngine.play()
        runCurrent()

        assertThat(vm.uiState.value.mediaItem).isEqualTo(audioItem)

        // Connect cast device
        castDeviceFlow.value = "Living Room Speaker"
        isCastConnectedFlow.value = true
        runCurrent()

        assertThat(vm.uiState.value.isCastConnected).isTrue()
        assertThat(vm.uiState.value.isCastingMedia).isTrue()
        verify { mockCastManager.startCasting(audioItem, any(), any()) }
        vm.onCleared()
    }
}
