package org.lumio.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.model.media.SavedStream
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

enum class StreamFilter {
    ALL,
    FAVORITES,
    IPTV,
    LIVE,
}

data class StreamsUiState(
    val streams: List<SavedStream> = emptyList(),
    val activeFilter: StreamFilter = StreamFilter.ALL,
    val isLoading: Boolean = false,
)

@HiltViewModel
class StreamsViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    private val _activeFilter = MutableStateFlow(StreamFilter.ALL)
    val activeFilter: StateFlow<StreamFilter> = _activeFilter.asStateFlow()

    val uiState: StateFlow<StreamsUiState> = combine(
        userDataRepository.userPreferences,
        _activeFilter,
    ) { prefs, filter ->
        val rawList = prefs.profile.recentStreams
        val parsed = rawList.map { SavedStream.fromSerialized(it) }
        val filtered = when (filter) {
            StreamFilter.ALL -> parsed
            StreamFilter.FAVORITES -> parsed.filter { it.isFavorite }
            StreamFilter.IPTV -> parsed.filter {
                it.protocol.contains("IPTV", ignoreCase = true)
            }
            StreamFilter.LIVE -> parsed.filter {
                it.protocol in listOf("HLS", "DASH", "RTSP", "RTMP")
            }
        }
        StreamsUiState(
            streams = filtered,
            activeFilter = filter,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StreamsUiState(isLoading = true),
    )

    fun setFilter(filter: StreamFilter) {
        _activeFilter.value = filter
    }

    fun saveStream(stream: SavedStream) {
        viewModelScope.launch {
            val prefs = userDataRepository.userPreferences.first()
            val rawList = prefs.profile.recentStreams
            for (raw in rawList) {
                val parsed = SavedStream.fromSerialized(raw)
                if (parsed.url.trim().equals(stream.url.trim(), ignoreCase = true)) {
                    userDataRepository.removeRecentStream(raw)
                }
            }
            userDataRepository.addRecentStream(stream.toSerializedString())
        }
    }

    fun removeStream(stream: SavedStream) {
        viewModelScope.launch {
            val prefs = userDataRepository.userPreferences.first()
            val rawList = prefs.profile.recentStreams
            for (raw in rawList) {
                val parsed = SavedStream.fromSerialized(raw)
                if (parsed.url.trim().equals(stream.url.trim(), ignoreCase = true)) {
                    userDataRepository.removeRecentStream(raw)
                }
            }
        }
    }

    fun toggleFavorite(stream: SavedStream) {
        val updated = stream.copy(isFavorite = !stream.isFavorite)
        saveStream(updated)
    }
}
