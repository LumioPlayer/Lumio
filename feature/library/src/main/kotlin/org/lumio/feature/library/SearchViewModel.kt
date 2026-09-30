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
import org.lumio.media.playback.api.PlaybackEngine
import javax.inject.Inject

enum class SearchFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
}

data class QuickFilter(
    val label: String,
    val query: String,
    val count: Int,
    val iconType: String = "FORMAT",
)

data class SearchSuggestion(
    val title: String,
    val subtitle: String,
    val type: String, // "TRACK", "ARTIST", "ALBUM", "VIDEO"
    val mediaItem: MediaItem? = null,
)

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.ALL,
    val isLoading: Boolean = false,
    val results: List<MediaItem> = emptyList(),
    val suggestions: List<SearchSuggestion> = emptyList(),
    val totalMediaCount: Int = 0,
    val positions: Map<String, PlaybackPosition> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
    val smartFilters: List<QuickFilter> = emptyList(),
    val topFolders: List<QuickFilter> = emptyList(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
    private val playbackEngine: PlaybackEngine,
    savedStateHandle: SavedStateHandle,
    @Dispatcher(AppDispatchers.Default) private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    fun playMediaWithContext(targetItem: MediaItem, resultList: List<MediaItem>, onReady: () -> Unit = {}) {
        viewModelScope.launch {
            val sameType = resultList.filter { if (targetItem.isAudio) it.isAudio else it.isVideo }
            val listToPlay = if (sameType.none { it.id == targetItem.id }) {
                listOf(targetItem) + sameType
            } else {
                sameType
            }
            val effectiveTargetIndex = listToPlay.indexOfFirst { it.id == targetItem.id }.coerceAtLeast(0)
            if (listToPlay.isNotEmpty()) {
                playbackEngine.load(listToPlay[effectiveTargetIndex], listToPlay, kotlin.time.Duration.ZERO)
                playbackEngine.play()
            }
            onReady()
        }
    }

    private val initialFilterArg = savedStateHandle.get<String>("filter")
    private val _query = MutableStateFlow(savedStateHandle.get<String>("initialQuery") ?: "")
    val query: StateFlow<String> = _query.asStateFlow()

    private val initialFilterEnum = when (initialFilterArg?.uppercase()) {
        "AUDIO" -> SearchFilter.AUDIO
        "VIDEOS" -> SearchFilter.VIDEOS
        else -> SearchFilter.ALL
    }
    private val _selectedFilter = MutableStateFlow(initialFilterEnum)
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

        // Compute dynamic smart filters from actual indexed media
        val formats = mutableListOf<QuickFilter>()
        val count4k = allMedia.count { (it.width ?: 0) >= 3840 || (it.height ?: 0) >= 2160 }
        if (count4k > 0) formats.add(QuickFilter("4K Ultra HD", "4K", count4k, "VIDEO"))

        val count1080p = allMedia.count { (it.height ?: 0) in 1000..2159 || (it.width ?: 0) in 1900..3839 }
        if (count1080p > 0) formats.add(QuickFilter("1080p Full HD", "1080", count1080p, "VIDEO"))

        val countFlac = allMedia.count { it.path.endsWith(".flac", ignoreCase = true) || it.mimeType.contains("flac", ignoreCase = true) }
        if (countFlac > 0) formats.add(QuickFilter("FLAC Lossless", "flac", countFlac, "AUDIO"))

        val countMp3 = allMedia.count { it.path.endsWith(".mp3", ignoreCase = true) || it.mimeType.contains("mpeg", ignoreCase = true) }
        if (countMp3 > 0) formats.add(QuickFilter("MP3 Audio", "mp3", countMp3, "AUDIO"))

        val countWav = allMedia.count { it.path.endsWith(".wav", ignoreCase = true) || it.mimeType.contains("wav", ignoreCase = true) }
        if (countWav > 0) formats.add(QuickFilter("WAV Audio", "wav", countWav, "AUDIO"))

        val folderCounts = mutableMapOf<String, Int>()
        allMedia.forEach { item ->
            val parent = java.io.File(item.path).parentFile?.name
            if (!parent.isNullOrBlank() && parent != "0" && parent != "emulated") {
                folderCounts[parent] = (folderCounts[parent] ?: 0) + 1
            }
        }
        val topFolders = folderCounts.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { QuickFilter(it.key, it.key, it.value, "FOLDER") }

        if (trimmedQuery.isBlank()) {
            SearchUiState(
                query = query,
                selectedFilter = filter,
                isLoading = false,
                results = emptyList(),
                totalMediaCount = allMedia.size,
                positions = positions,
                recentSearches = recent,
                smartFilters = formats,
                topFolders = topFolders,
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

            val suggestions = if (trimmedQuery.isNotBlank()) {
                val q = trimmedQuery.lowercase()
                val list = mutableListOf<SearchSuggestion>()

                ranked.take(4).forEach { item ->
                    list.add(
                        SearchSuggestion(
                            title = item.title,
                            subtitle = item.artist ?: if (item.isVideo) "Video" else "Audio",
                            type = if (item.isVideo) "VIDEO" else "TRACK",
                            mediaItem = item,
                        )
                    )
                }

                filteredByType.mapNotNull { it.artist }.distinct()
                    .filter { it.lowercase().contains(q) }
                    .take(2)
                    .forEach { artist ->
                        list.add(
                            SearchSuggestion(
                                title = artist,
                                subtitle = "Artist",
                                type = "ARTIST",
                            )
                        )
                    }

                filteredByType.mapNotNull { it.album }.distinct()
                    .filter { it.lowercase().contains(q) }
                    .take(2)
                    .forEach { album ->
                        list.add(
                            SearchSuggestion(
                                title = album,
                                subtitle = "Album",
                                type = "ALBUM",
                            )
                        )
                    }

                list
            } else {
                emptyList()
            }

            SearchUiState(
                query = query,
                selectedFilter = filter,
                isLoading = false,
                results = ranked,
                suggestions = suggestions,
                totalMediaCount = allMedia.size,
                positions = positions,
                recentSearches = recent,
                smartFilters = formats,
                topFolders = topFolders,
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
