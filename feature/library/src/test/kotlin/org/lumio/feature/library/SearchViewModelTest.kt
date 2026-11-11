package org.lumio.feature.library

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.media.MediaItem
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockMediaRepo = mockk<MediaRepository>(relaxed = true)
    private val mockUserDataRepo = mockk<UserDataRepository>(relaxed = true)
    private val mockPlaybackEngine = mockk<org.lumio.media.playback.api.PlaybackEngine>(relaxed = true)

    private val videoItem = MediaItem(
        id = "v1",
        title = "Inception Trailer",
        path = "/storage/Videos/inception.mp4",
        mimeType = "video/mp4",
        width = 1920,
        height = 1080,
    )
    private val audioItem = MediaItem(
        id = "a1",
        title = "Bohemian Rhapsody",
        artist = "Queen",
        album = "A Night at the Opera",
        path = "/storage/Music/queen.flac",
        mimeType = "audio/flac",
    )

    private lateinit var viewModel: SearchViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { mockMediaRepo.getAllMedia() } returns flowOf(listOf(videoItem, audioItem))
        every { mockMediaRepo.getAllPlaybackPositions() } returns flowOf(emptyMap())
        every { mockUserDataRepo.userPreferences } returns flowOf(UserPreferences())

        viewModel = SearchViewModel(
            mediaRepository = mockMediaRepo,
            userDataRepository = mockUserDataRepo,
            playbackEngine = mockPlaybackEngine,
            savedStateHandle = SavedStateHandle(),
            defaultDispatcher = testDispatcher,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * `uiState` is a cold `stateIn(WhileSubscribed)` flow — its upstream only runs while it has
     * a collector (matching the other library ViewModels). Tests must therefore actively collect
     * it for `.value` to advance past the initial state.
     */
    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
    }

    @Test
    fun initialQuery_isDebouncedAndRanksMatchingItems() = runTest(testDispatcher) {
        collectUiState()
        advanceUntilIdle()

        viewModel.onQueryChange("Queen")
        advanceTimeBy(300)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.results).hasSize(1)
        assertThat(state.results.first().title).isEqualTo("Bohemian Rhapsody")
    }

    @Test
    fun filter_videos_excludesAudioResults() = runTest(testDispatcher) {
        collectUiState()
        advanceUntilIdle()

        viewModel.onFilterSelect(SearchFilter.VIDEOS)
        viewModel.onQueryChange("e") // matches both inception and bohemian
        advanceTimeBy(300)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.results).hasSize(1)
        assertThat(state.results.first().id).isEqualTo("v1")
    }

    @Test
    fun filter_audio_excludesVideoResults() = runTest(testDispatcher) {
        collectUiState()
        advanceUntilIdle()

        viewModel.onFilterSelect(SearchFilter.AUDIO)
        viewModel.onQueryChange("e")
        advanceTimeBy(300)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.results).hasSize(1)
        assertThat(state.results.first().id).isEqualTo("a1")
    }

    @Test
    fun recentSearches_trackingWorksCorrectly() = runTest(testDispatcher) {
        collectUiState()
        advanceUntilIdle()

        viewModel.saveSearchQuery("Hans Zimmer")
        viewModel.saveSearchQuery("Pink Floyd")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.recentSearches).containsExactly("Pink Floyd", "Hans Zimmer").inOrder()

        viewModel.removeRecentSearch("Hans Zimmer")
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.recentSearches).containsExactly("Pink Floyd")

        viewModel.clearRecentSearches()
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.recentSearches).isEmpty()
    }

    @Test
    fun clearQuery_immediatelyResetsResults() = runTest(testDispatcher) {
        collectUiState()
        advanceUntilIdle()

        viewModel.onQueryChange("Inception")
        advanceTimeBy(300)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.results).isNotEmpty()

        viewModel.clearQuery()
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.results).isEmpty()
    }
}
