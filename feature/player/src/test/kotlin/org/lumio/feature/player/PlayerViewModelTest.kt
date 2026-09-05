package org.lumio.feature.player

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.MockPlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockEngine = MockPlaybackEngine()
    private val mockMediaRepo = mockk<MediaRepository>(relaxed = true)
    private val mockUserDataRepo = mockk<UserDataRepository>(relaxed = true)
    private val savedStateHandle = SavedStateHandle()

    private lateinit var viewModel: PlayerViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { mockUserDataRepo.userPreferences } returns flowOf(UserPreferences())

        viewModel = PlayerViewModel(
            playbackEngine = mockEngine,
            mediaRepository = mockMediaRepo,
            userDataRepository = mockUserDataRepo,
            savedStateHandle = savedStateHandle,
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

        coEvery { mockMediaRepo.getMediaItem("item-101") } returns flowOf(testItem)
        coEvery { mockMediaRepo.getPlaybackPosition("item-101") } returns flowOf(savedPosition)

        viewModel.loadMedia("item-101")
        runCurrent()

        assertThat(mockEngine.lastLoadedUri).isEqualTo("item-101")
        assertThat(mockEngine.position.value).isEqualTo(15.seconds)
        assertThat(viewModel.uiState.value.mediaItem).isEqualTo(testItem)
        viewModel.onCleared()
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
}
