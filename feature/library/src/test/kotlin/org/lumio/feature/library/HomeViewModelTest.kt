package org.lumio.feature.library

import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.data.repository.MediaRepository

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockMediaRepo = mockk<MediaRepository>(relaxed = true)

    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        val item1 = MediaItem(id = "1", title = "Movie 1", durationMs = 7200_000L)
        val item2 = MediaItem(id = "2", title = "Movie 2", durationMs = 3600_000L)
        val folder = Folder(id = "f1", name = "Downloads", path = "/storage/Downloads", uri = "file:///storage/Downloads", parentId = null, itemCount = 2, totalSizeBytes = 1000L)

        coEvery { mockMediaRepo.getContinueWatching() } returns flowOf(listOf(item1))
        coEvery { mockMediaRepo.getRecentlyAdded() } returns flowOf(listOf(item2))
        coEvery { mockMediaRepo.getFolders() } returns flowOf(listOf(folder))
        coEvery { mockMediaRepo.getAllMedia() } returns flowOf(listOf(item1, item2))
        coEvery { mockMediaRepo.getAllPlaybackPositions() } returns flowOf(emptyMap())

        viewModel = HomeViewModel(mediaRepository = mockMediaRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_combinesDataFromRepository() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state).isInstanceOf(HomeUiState.Success::class.java)

        val successState = state as HomeUiState.Success
        assertThat(successState.heroItem?.title).isEqualTo("Movie 1")
        assertThat(successState.continueWatching).hasSize(1)
        assertThat(successState.recentlyAdded).hasSize(1)
        assertThat(successState.folders).hasSize(1)
        assertThat(successState.allVideos).hasSize(2)
    }

    @Test
    fun rescan_invokesMediaRepositoryRescan() = runTest(testDispatcher) {
        viewModel.rescan()
        advanceUntilIdle()

        coVerify(atLeast = 1) { mockMediaRepo.rescanMedia() }
    }
}
