package org.lumio.feature.library

import com.google.common.truth.Truth.assertThat
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.lumio.core.model.media.SavedStream
import org.lumio.data.datastore.model.ProfilePreferences
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository

@OptIn(ExperimentalCoroutinesApi::class)
class StreamsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockUserDataRepo = mockk<UserDataRepository>(relaxed = true)

    private val stream1 = SavedStream(
        url = "https://example.com/live/playlist.m3u8",
        title = "News 24/7",
        protocol = "HLS",
        isFavorite = true,
    )
    private val stream2 = SavedStream(
        url = "https://example.com/playlist.m3u",
        title = "IPTV World",
        protocol = "IPTV M3U",
        isFavorite = false,
    )
    private val stream3 = SavedStream(
        url = "rtsp://192.168.1.100:554/cam",
        title = "Security Cam",
        protocol = "RTSP",
        isFavorite = false,
    )

    private val initialPreferences = UserPreferences(
        profile = ProfilePreferences(
            recentStreams = listOf(
                stream1.toSerializedString(),
                stream2.toSerializedString(),
                stream3.toSerializedString(),
            ),
        ),
    )

    private lateinit var viewModel: StreamsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { mockUserDataRepo.userPreferences } returns flowOf(initialPreferences)
        viewModel = StreamsViewModel(userDataRepository = mockUserDataRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState emits all parsed streams initially`() = runTest(testDispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertThat(state.streams).hasSize(3)
        assertThat(state.streams[0].title).isEqualTo("News 24/7")
        assertThat(state.streams[0].isFavorite).isTrue()
        assertThat(state.streams[1].protocol).isEqualTo("IPTV M3U")
    }

    @Test
    fun `filter favorites returns only favorite streams`() = runTest(testDispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
        viewModel.setFilter(StreamFilter.FAVORITES)
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertThat(state.streams).hasSize(1)
        assertThat(state.streams[0].title).isEqualTo("News 24/7")
    }

    @Test
    fun `filter IPTV returns only IPTV streams`() = runTest(testDispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
        viewModel.setFilter(StreamFilter.IPTV)
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertThat(state.streams).hasSize(1)
        assertThat(state.streams[0].title).isEqualTo("IPTV World")
    }

    @Test
    fun `filter live returns HLS and RTSP streams`() = runTest(testDispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
        viewModel.setFilter(StreamFilter.LIVE)
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertThat(state.streams).hasSize(2)
    }

    @Test
    fun `saveStream adds stream to repository`() = runTest(testDispatcher) {
        val newStream = SavedStream(
            url = "https://example.com/dash/stream.mpd",
            title = "DASH Live",
            protocol = "DASH",
        )
        viewModel.saveStream(newStream)
        advanceUntilIdle()
        coVerify { mockUserDataRepo.addRecentStream(newStream.toSerializedString()) }
    }

    @Test
    fun `toggleFavorite updates favorite state and saves`() = runTest(testDispatcher) {
        advanceUntilIdle()
        viewModel.toggleFavorite(stream2)
        advanceUntilIdle()
        val toggled = stream2.copy(isFavorite = true)
        coVerify { mockUserDataRepo.addRecentStream(toggled.toSerializedString()) }
    }
}
