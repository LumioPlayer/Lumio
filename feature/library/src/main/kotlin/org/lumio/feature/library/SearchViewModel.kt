package org.lumio.feature.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

enum class SearchFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
}

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.ALL,
    val isLoading: Boolean = false,
    val results: List<MediaItem> = emptyList(),
    val totalMediaCount: Int = 0,
    val positions: Map<String, PlaybackPosition> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
    savedStateHandle: SavedStateHandle,
    @Dispatcher(AppDispatchers.Default) private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _query = MutableStateFlow(savedStateHandle.get<String>("initialQuery") ?: "")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedFilter = MutableStateFlow(SearchFilter.ALL)
    val selectedFilter: StateFlow<SearchFilter> = _selectedFilter.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.viewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = "GRID",
        )

    private val allMediaFlow = mediaRepository.getAllMedia()
    private val positionsFlow = mediaRepository.getAllPlaybackPositions()

    @OptIn(FlowPreview::class)
    private val debouncedQuery = _query.debounce { if (it.isEmpty()) 0L else 180L }

    val uiState: StateFlow<SearchUiState> = combine(
        debouncedQuery,
        _selectedFilter,
        allMediaFlow,
        positionsFlow,
        _recentSearches,
    ) { query, filter, allMedia, positions, recent ->
        val trimmedQuery = query.trim()
        val filteredByType = when (filter) {
            SearchFilter.ALL -> allMedia
            SearchFilter.VIDEOS -> allMedia.filter { it.isVideo }
            SearchFilter.AUDIO -> allMedia.filter { it.isAudio }
        }

        if (trimmedQuery.isBlank()) {
            SearchUiState(
                query = query,
                selectedFilter = filter,
                isLoading = false,
                results = emptyList(),
                totalMediaCount = allMedia.size,
                positions = positions,
                recentSearches = recent,
            )
        } else {
            val terms = trimmedQuery.lowercase().split("\\s+".toRegex()).filter { it.isNotBlank() }
            val scoredItems = filteredByType.mapNotNull { item ->
                val titleLower = item.title.lowercase()
                val artistLower = item.artist?.lowercase().orEmpty()
                val albumLower = item.album?.lowercase().orEmpty()
                val pathLower = item.path.lowercase()

                val matchesAll = terms.all { term ->
                    titleLower.contains(term) ||
                        artistLower.contains(term) ||
                        albumLower.contains(term) ||
                        pathLower.contains(term)
                }

                if (!matchesAll) return@mapNotNull null

                var score = 0
                if (titleLower == trimmedQuery.lowercase()) score += 1000
                if (titleLower.startsWith(trimmedQuery.lowercase())) score += 500
                if (artistLower.startsWith(trimmedQuery.lowercase())) score += 300

                terms.forEach { term ->
                    if (titleLower.contains(term)) score += 100
                    if (artistLower.contains(term)) score += 50
                    if (albumLower.contains(term)) score += 25
                }

                item to score
            }

            val ranked = scoredItems.sortedWith(
                compareByDescending<Pair<MediaItem, Int>> { it.second }
                    .thenBy { it.first.title.lowercase() }
            ).map { it.first }

            SearchUiState(
                query = query,
                selectedFilter = filter,
                isLoading = false,
                results = ranked,
                totalMediaCount = allMedia.size,
                positions = positions,
                recentSearches = recent,
            )
        }
    }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SearchUiState(isLoading = true),
        )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun onFilterSelect(filter: SearchFilter) {
        _selectedFilter.value = filter
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun saveSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            _recentSearches.update { list ->
                (listOf(trimmed) + list.filterNot { it.equals(trimmed, ignoreCase = true) }).take(8)
            }
        }
    }

    fun removeRecentSearch(query: String) {
        _recentSearches.update { list ->
            list.filterNot { it.equals(query, ignoreCase = true) }
        }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
    }

    fun setViewMode(mode: String) {
        viewModelScope.launch {
            userDataRepository.setViewMode(mode)
        }
    }
}
