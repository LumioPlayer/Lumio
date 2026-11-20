package org.lumio.feature.library

import android.content.Context
import android.content.res.Configuration
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import org.lumio.core.designsystem.component.topbar.TranslucentStatusBarScrim
import org.lumio.core.designsystem.component.topbar.rememberScrollDrivenBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.chip.LumioSegmentedControl
import org.lumio.core.designsystem.component.card.FolderCard
import org.lumio.core.designsystem.component.card.FolderDetailedListItem
import org.lumio.core.designsystem.component.card.FolderListItem
import org.lumio.core.designsystem.component.card.getFolderCategoryIcon
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.FoldersSkeleton
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectBottomDock
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import org.lumio.core.designsystem.component.topbar.MultiSelectTopBar
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.core.platform.storage.FileOperationResult
import org.lumio.core.platform.storage.FileOperationsHelper
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.PlaybackEngine
import java.io.File
import javax.inject.Inject
import kotlin.time.Duration

data class Breadcrumb(
    val name: String,
    val path: String,
)

data class FolderContents(
    val currentPath: String,
    val breadcrumbs: List<Breadcrumb>,
    val subfolders: List<Folder>,
    val mediaFiles: List<MediaItem>,
    val isLoading: Boolean = false,
)

enum class FolderSortOrder(val label: String) {
    NAME_ASC("Name (A-Z)"),
    NAME_DESC("Name (Z-A)"),
    DATE_DESC("Date Modified (Newest)"),
    SIZE_DESC("File Size (Largest)"),
    TYPE("Type (Audio / Video)"),
}

enum class FolderDisplayMode(val label: String) {
    MEDIA_FOLDERS("Media Folders"),
    FILE_TREE("Storage Tree"),
}

enum class FolderMediaFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
    private val playbackEngine: PlaybackEngine,
) : ViewModel() {

    fun playQueue(items: List<MediaItem>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (items.isEmpty()) return
        val listToPlay = if (shuffle) items.shuffled() else items
        val targetIndex = if (shuffle) 0 else startIndex.coerceIn(0, listToPlay.lastIndex)
        val targetItem = listToPlay[targetIndex]
        viewModelScope.launch {
            playbackEngine.load(targetItem, listToPlay, Duration.ZERO)
            playbackEngine.play()
        }
    }

    private val defaultRootPath = Environment.getExternalStorageDirectory().absolutePath

    private val currentPathFlow = MutableStateFlow(defaultRootPath)

    private val _mediaFilter = MutableStateFlow(FolderMediaFilter.ALL)
    val mediaFilter: StateFlow<FolderMediaFilter> = _mediaFilter.asStateFlow()

    fun setMediaFilter(filter: FolderMediaFilter) {
        _mediaFilter.value = filter
    }

    val playlists: StateFlow<List<Playlist>> = mediaRepository.getPlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val allMediaFolders: StateFlow<List<Folder>> = mediaRepository.getFolders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val allMedia: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun addMediaToPlaylist(playlistId: String, mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
        }
    }

    fun addMultipleToPlaylist(playlistId: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.addMediaListToPlaylist(playlistId, mediaItemIds)
        }
    }

    fun createPlaylistAndAddMedia(title: String, mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.createPlaylistWithMedia(title, listOf(mediaItemId))
        }
    }

    fun createPlaylistWithMedia(title: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.createPlaylistWithMedia(title, mediaItemIds)
        }
    }

    fun importM3uFile(file: java.io.File, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val content = withContext(Dispatchers.IO) { file.readText() }
                val playlistId = mediaRepository.importM3uPlaylist(file.nameWithoutExtension, content)
                onComplete(playlistId)
            } catch (e: Exception) {
                // Ignore or log error
            }
        }
    }

    fun deleteMediaItem(
        item: MediaItem,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            when (val res = FileDeletionHelper.deleteFile(context, item.uri, item.path)) {
                is DeletionResult.Success -> {
                    mediaRepository.deleteMediaItem(item.id)
                    onComplete()
                }
                is DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is DeletionResult.Error -> {
                    Toast.makeText(context, "Could not delete: ${res.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun deleteMediaItems(
        items: List<MediaItem>,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val uris = items.mapNotNull { if (it.uri.isNotBlank()) android.net.Uri.parse(it.uri) else null }
            when (val res = FileDeletionHelper.deleteMultipleFiles(context, uris)) {
                is DeletionResult.Success -> {
                    items.forEach { mediaRepository.deleteMediaItem(it.id) }
                    onComplete()
                }
                is DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is DeletionResult.Error -> {
                    Toast.makeText(context, "Could not delete: ${res.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun onConsentDeleteSuccess(itemIds: List<String>) {
        viewModelScope.launch {
            itemIds.forEach { mediaRepository.deleteMediaItemFromDatabaseOnly(it) }
        }
    }

    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.folderViewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences().library.folderViewMode,
        )

    val sortOrder: StateFlow<FolderSortOrder> = userDataRepository.userPreferences
        .map { prefs ->
            runCatching { FolderSortOrder.valueOf(prefs.library.sortOrder) }.getOrDefault(FolderSortOrder.NAME_ASC)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = runCatching { FolderSortOrder.valueOf(userDataRepository.getCachedPreferences().library.sortOrder) }.getOrDefault(FolderSortOrder.NAME_ASC),
        )

    val displayMode: StateFlow<FolderDisplayMode> = userDataRepository.userPreferences
        .map { prefs ->
            runCatching { FolderDisplayMode.valueOf(prefs.library.foldersDisplayMode) }.getOrDefault(FolderDisplayMode.MEDIA_FOLDERS)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = runCatching { FolderDisplayMode.valueOf(userDataRepository.getCachedPreferences().library.foldersDisplayMode) }.getOrDefault(FolderDisplayMode.MEDIA_FOLDERS),
        )

    companion object {
        private val memoryCache = java.util.concurrent.ConcurrentHashMap<String, FolderContents>()
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val rootPath = defaultRootPath
            val isAtRoot = true
            val mediaBreadcrumbs = buildBreadcrumbs(rootPath, rootPath, FolderDisplayMode.MEDIA_FOLDERS)
            val treeBreadcrumbs = buildBreadcrumbs(rootPath, rootPath, FolderDisplayMode.FILE_TREE)
            val mediaPreloaded = getPreloadedFolderContents(rootPath, mediaBreadcrumbs, isAtRoot, FolderDisplayMode.MEDIA_FOLDERS)
            memoryCache["$rootPath:${FolderDisplayMode.MEDIA_FOLDERS.name}:ALL"] = mediaPreloaded
            val treePreloaded = getPreloadedFolderContents(rootPath, treeBreadcrumbs, isAtRoot, FolderDisplayMode.FILE_TREE)
            memoryCache["$rootPath:${FolderDisplayMode.FILE_TREE.name}:ALL"] = treePreloaded
        }
    }

    private fun getPreloadedFolderContents(
        normalizedCurrent: String,
        breadcrumbs: List<Breadcrumb>,
        isAtRoot: Boolean,
        mode: FolderDisplayMode,
    ): FolderContents {
        val cachedMedia = mediaRepository.getCachedMedia()
        if (cachedMedia.isNotEmpty()) {
            if (isAtRoot) {
                if (mode == FolderDisplayMode.MEDIA_FOLDERS) {
                    val subfolderMap = mutableMapOf<String, Folder>()
                    for (item in cachedMedia) {
                        val itemPath = item.path.ifBlank { item.uri }
                        val slashIdx = if (itemPath.startsWith("/")) itemPath.lastIndexOf('/') else -1
                        val subfolderPath = if (slashIdx > 0) itemPath.substring(0, slashIdx) else item.folderId.ifBlank { "Media" }
                        val subfolderName = if (slashIdx > 0) {
                            val prevSlash = itemPath.lastIndexOf('/', slashIdx - 1)
                            if (prevSlash != -1) itemPath.substring(prevSlash + 1, slashIdx) else subfolderPath
                        } else {
                            item.folderName.ifBlank { "Media" }
                        }
                        val existing = subfolderMap[subfolderPath]
                        val itemArt = item.uri.ifBlank { item.path }
                        if (existing == null) {
                            subfolderMap[subfolderPath] = Folder(
                                id = subfolderPath,
                                name = subfolderName,
                                path = subfolderPath,
                                uri = if (subfolderPath.startsWith("/")) "file://$subfolderPath" else subfolderPath,
                                itemCount = 1,
                                totalSizeBytes = item.sizeBytes,
                                previewUris = if (itemArt.isNotBlank()) listOf(itemArt) else emptyList(),
                                isAudioOnly = item.isAudio,
                                lastModified = item.modifiedAt.coerceAtLeast(item.addedAt),
                            )
                        } else {
                            val updatedPreviews = if (existing.previewUris.size < 3 && itemArt.isNotBlank() && itemArt !in existing.previewUris) {
                                existing.previewUris + itemArt
                            } else {
                                existing.previewUris
                            }
                            subfolderMap[subfolderPath] = existing.copy(
                                itemCount = existing.itemCount + 1,
                                totalSizeBytes = existing.totalSizeBytes + item.sizeBytes,
                                previewUris = updatedPreviews,
                                isAudioOnly = existing.isAudioOnly && item.isAudio,
                                lastModified = maxOf(existing.lastModified, item.modifiedAt.coerceAtLeast(item.addedAt)),
                            )
                        }
                    }
                    val contents = FolderContents(
                        currentPath = normalizedCurrent,
                        breadcrumbs = breadcrumbs,
                        subfolders = subfolderMap.values.sortedBy { it.name.lowercase() },
                        mediaFiles = emptyList(),
                        isLoading = false,
                    )
                    memoryCache["$normalizedCurrent:${mode.name}:ALL"] = contents
                    return contents
                } else if (mode == FolderDisplayMode.FILE_TREE) {
                    val subfolderMap = mutableMapOf<String, Folder>()
                    for (item in cachedMedia) {
                        val itemPath = item.path.ifBlank { item.uri }
                        if (itemPath.startsWith(normalizedCurrent)) {
                            val rel = itemPath.removePrefix(normalizedCurrent).removePrefix("/")
                            val slashIdx = rel.indexOf('/')
                            if (slashIdx != -1) {
                                val subfolderName = rel.substring(0, slashIdx)
                                val subfolderPath = "$normalizedCurrent/$subfolderName"
                                val existing = subfolderMap[subfolderPath]
                                val itemArt = item.uri.ifBlank { item.path }
                                if (existing == null) {
                                    subfolderMap[subfolderPath] = Folder(
                                        id = subfolderPath,
                                        name = subfolderName,
                                        path = subfolderPath,
                                        uri = subfolderPath,
                                        itemCount = 1,
                                        totalSizeBytes = item.sizeBytes,
                                        previewUris = if (itemArt.isNotBlank()) listOf(itemArt) else emptyList(),
                                        isAudioOnly = item.isAudio,
                                        lastModified = item.modifiedAt.coerceAtLeast(item.addedAt),
                                    )
                                } else {
                                    val updatedPreviews = if (existing.previewUris.size < 3 && itemArt.isNotBlank() && itemArt !in existing.previewUris) {
                                        existing.previewUris + itemArt
                                    } else {
                                        existing.previewUris
                                    }
                                    subfolderMap[subfolderPath] = existing.copy(
                                        itemCount = existing.itemCount + 1,
                                        totalSizeBytes = existing.totalSizeBytes + item.sizeBytes,
                                        previewUris = updatedPreviews,
                                        isAudioOnly = existing.isAudioOnly && item.isAudio,
                                        lastModified = maxOf(existing.lastModified, item.modifiedAt.coerceAtLeast(item.addedAt)),
                                    )
                                }
                            }
                        }
                    }
                    val contents = FolderContents(
                        currentPath = normalizedCurrent,
                        breadcrumbs = breadcrumbs,
                        subfolders = subfolderMap.values.filter { it.itemCount > 0 }.sortedBy { it.name.lowercase() },
                        mediaFiles = emptyList(),
                        isLoading = false,
                    )
                    memoryCache["$normalizedCurrent:${mode.name}:ALL"] = contents
                    return contents
                }
            } else {
                // Preload contents when !isAtRoot
                val subfolderMap = mutableMapOf<String, Folder>()
                val filesInCurrentDir = mutableListOf<MediaItem>()
                if (mode == FolderDisplayMode.MEDIA_FOLDERS) {
                    for (item in cachedMedia) {
                        val itemPath = item.path.ifBlank { item.uri }
                        val slashIdx = if (itemPath.startsWith("/")) itemPath.lastIndexOf('/') else -1
                        val parentPath = if (slashIdx > 0) itemPath.substring(0, slashIdx) else null
                        if (parentPath == normalizedCurrent || item.folderId == normalizedCurrent || (parentPath == null && itemPath.startsWith(normalizedCurrent))) {
                            filesInCurrentDir.add(item)
                        }
                    }
                } else {
                    for (item in cachedMedia) {
                        val itemPath = item.path.ifBlank { item.uri }
                        if (itemPath.startsWith(normalizedCurrent)) {
                            val rel = itemPath.removePrefix(normalizedCurrent).removePrefix("/")
                            val slashIdx = rel.indexOf('/')
                            if (slashIdx != -1) {
                                val subfolderName = rel.substring(0, slashIdx)
                                val subfolderPath = "$normalizedCurrent/$subfolderName"
                                val existing = subfolderMap[subfolderPath]
                                val itemArt = item.uri.ifBlank { item.path }
                                if (existing == null) {
                                    subfolderMap[subfolderPath] = Folder(
                                        id = subfolderPath,
                                        name = subfolderName,
                                        path = subfolderPath,
                                        uri = subfolderPath,
                                        itemCount = 1,
                                        totalSizeBytes = item.sizeBytes,
                                        previewUris = if (itemArt.isNotBlank()) listOf(itemArt) else emptyList(),
                                        isAudioOnly = item.isAudio,
                                        lastModified = item.modifiedAt.coerceAtLeast(item.addedAt),
                                    )
                                } else {
                                    val updatedPreviews = if (existing.previewUris.size < 3 && itemArt.isNotBlank() && itemArt !in existing.previewUris) {
                                        existing.previewUris + itemArt
                                    } else {
                                        existing.previewUris
                                    }
                                    subfolderMap[subfolderPath] = existing.copy(
                                        itemCount = existing.itemCount + 1,
                                        totalSizeBytes = existing.totalSizeBytes + item.sizeBytes,
                                        previewUris = updatedPreviews,
                                        isAudioOnly = existing.isAudioOnly && item.isAudio,
                                        lastModified = maxOf(existing.lastModified, item.modifiedAt.coerceAtLeast(item.addedAt)),
                                    )
                                }
                            } else if (rel.isNotEmpty()) {
                                filesInCurrentDir.add(item)
                            }
                        }
                    }
                }
                val contents = FolderContents(
                    currentPath = normalizedCurrent,
                    breadcrumbs = breadcrumbs,
                    subfolders = subfolderMap.values.filter { it.itemCount > 0 }.sortedBy { it.name.lowercase() },
                    mediaFiles = filesInCurrentDir.sortedBy { it.title.lowercase() },
                    isLoading = false,
                )
                memoryCache["$normalizedCurrent:${mode.name}:ALL"] = contents
                return contents
            }
        }
        return FolderContents(
            currentPath = normalizedCurrent,
            breadcrumbs = breadcrumbs,
            subfolders = emptyList(),
            mediaFiles = emptyList(),
            isLoading = cachedMedia.isEmpty(),
        )
    }

    val folderContents: StateFlow<FolderContents> = combine(
        currentPathFlow,
        displayMode,
        _mediaFilter,
    ) { path, mode, filter -> Triple(path, mode, filter) }
        .flatMapLatest { (currentPath, mode, filter) ->
            val normalizedCurrent = normalizePath(currentPath)
            val isAtRoot = normalizedCurrent == defaultRootPath || normalizedCurrent == "/" || normalizedCurrent == "/storage/emulated/0"
            val breadcrumbs = buildBreadcrumbs(normalizedCurrent, defaultRootPath, mode)
            val cacheKey = "$normalizedCurrent:${mode.name}:${filter.name}"
            val cached = memoryCache[cacheKey] ?: memoryCache["$normalizedCurrent:${mode.name}:ALL"]
            flow {
                if (cached != null) {
                    emit(cached.copy(breadcrumbs = breadcrumbs, isLoading = false))
                } else {
                    val preloaded = getPreloadedFolderContents(normalizedCurrent, breadcrumbs, isAtRoot, mode)
                    emit(preloaded)
                }

                combine(
                    allMedia,
                    sortOrder,
                ) { rawMedia, sort ->
                    withContext(Dispatchers.IO) {
                        val allMedia = when (filter) {
                            FolderMediaFilter.ALL -> rawMedia
                            FolderMediaFilter.VIDEOS -> rawMedia.filter { it.isVideo }
                            FolderMediaFilter.AUDIO -> rawMedia.filter { it.isAudio }
                        }

                        val subfolderMap = mutableMapOf<String, Folder>()
                        val filesInCurrentDir = mutableListOf<MediaItem>()

                        if (isAtRoot && mode == FolderDisplayMode.MEDIA_FOLDERS) {
                            // MX Player style: Show all folders that directly contain media files as independent entries
                            for (item in allMedia) {
                                val itemPath = item.path.ifBlank { item.uri }
                                val slashIdx = if (itemPath.startsWith("/")) itemPath.lastIndexOf('/') else -1
                                val subfolderPath = if (slashIdx > 0) itemPath.substring(0, slashIdx) else item.folderId.ifBlank { "Media" }
                                val subfolderName = if (slashIdx > 0) {
                                    val prevSlash = itemPath.lastIndexOf('/', slashIdx - 1)
                                    if (prevSlash != -1) itemPath.substring(prevSlash + 1, slashIdx) else subfolderPath
                                } else {
                                    item.folderName.ifBlank { "Media" }
                                }
                                val existing = subfolderMap[subfolderPath]
                                val itemArt = item.uri.ifBlank { item.path }
                                if (existing == null) {
                                    subfolderMap[subfolderPath] = Folder(
                                        id = subfolderPath,
                                        name = subfolderName,
                                        path = subfolderPath,
                                        uri = if (subfolderPath.startsWith("/")) "file://$subfolderPath" else subfolderPath,
                                        itemCount = 1,
                                        totalSizeBytes = item.sizeBytes,
                                        previewUris = if (itemArt.isNotBlank()) listOf(itemArt) else emptyList(),
                                        isAudioOnly = item.isAudio,
                                        lastModified = item.modifiedAt.coerceAtLeast(item.addedAt),
                                    )
                                } else {
                                    val updatedPreviews = if (existing.previewUris.size < 3 && itemArt.isNotBlank() && itemArt !in existing.previewUris) {
                                        existing.previewUris + itemArt
                                    } else {
                                        existing.previewUris
                                    }
                                    subfolderMap[subfolderPath] = existing.copy(
                                        itemCount = existing.itemCount + 1,
                                        totalSizeBytes = existing.totalSizeBytes + item.sizeBytes,
                                        previewUris = updatedPreviews,
                                        isAudioOnly = existing.isAudioOnly && item.isAudio,
                                        lastModified = maxOf(existing.lastModified, item.modifiedAt.coerceAtLeast(item.addedAt)),
                                    )
                                }
                            }
                        } else if (!isAtRoot && mode == FolderDisplayMode.MEDIA_FOLDERS) {
                            // Inside a selected Media Folder: directly show all media files belonging to it.
                            for (item in allMedia) {
                                val itemPath = item.path.ifBlank { item.uri }
                                val slashIdx = if (itemPath.startsWith("/")) itemPath.lastIndexOf('/') else -1
                                val parentPath = if (slashIdx > 0) itemPath.substring(0, slashIdx) else null
                                if (parentPath == normalizedCurrent || item.folderId == normalizedCurrent || (parentPath == null && itemPath.startsWith(normalizedCurrent))) {
                                    filesInCurrentDir.add(item)
                                }
                            }
                        } else {
                            // Directory tree explorer
                            for (item in allMedia) {
                                val itemPath = item.path.ifBlank { item.uri }
                                if (itemPath.startsWith(normalizedCurrent)) {
                                    val rel = itemPath.removePrefix(normalizedCurrent).removePrefix("/")
                                    val slashIdx = rel.indexOf('/')
                                    if (slashIdx != -1) {
                                        val subfolderName = rel.substring(0, slashIdx)
                                        val subfolderPath = "$normalizedCurrent/$subfolderName"
                                        val existing = subfolderMap[subfolderPath]
                                        val itemArt = item.uri.ifBlank { item.path }
                                        if (existing == null) {
                                            subfolderMap[subfolderPath] = Folder(
                                                id = subfolderPath,
                                                name = subfolderName,
                                                path = subfolderPath,
                                                uri = subfolderPath,
                                                itemCount = 1,
                                                totalSizeBytes = item.sizeBytes,
                                                previewUris = if (itemArt.isNotBlank()) listOf(itemArt) else emptyList(),
                                                isAudioOnly = item.isAudio,
                                            )
                                        } else {
                                            val updatedPreviews = if (existing.previewUris.size < 3 && itemArt.isNotBlank() && itemArt !in existing.previewUris) {
                                                existing.previewUris + itemArt
                                            } else {
                                                existing.previewUris
                                            }
                                            subfolderMap[subfolderPath] = existing.copy(
                                                itemCount = existing.itemCount + 1,
                                                totalSizeBytes = existing.totalSizeBytes + item.sizeBytes,
                                                previewUris = updatedPreviews,
                                                isAudioOnly = existing.isAudioOnly && item.isAudio,
                                            )
                                        }
                                    } else if (rel.isNotEmpty()) {
                                        filesInCurrentDir.add(item)
                                    }
                                }
                            }
                        }

                        val activeFolders = subfolderMap.values.filter { it.itemCount > 0 }

                        val sortedFolders = when (sort) {
                            FolderSortOrder.NAME_ASC -> activeFolders.sortedBy { it.name.lowercase() }
                            FolderSortOrder.NAME_DESC -> activeFolders.sortedByDescending { it.name.lowercase() }
                            FolderSortOrder.DATE_DESC -> activeFolders.sortedByDescending { it.lastModified }
                            FolderSortOrder.SIZE_DESC -> activeFolders.sortedByDescending { it.totalSizeBytes }
                            FolderSortOrder.TYPE -> activeFolders.sortedBy { it.name.lowercase() }
                        }

                        val sortedFiles = when (sort) {
                            FolderSortOrder.NAME_ASC -> filesInCurrentDir.sortedBy { it.title.lowercase() }
                            FolderSortOrder.NAME_DESC -> filesInCurrentDir.sortedByDescending { it.title.lowercase() }
                            FolderSortOrder.DATE_DESC -> filesInCurrentDir.sortedByDescending { it.modifiedAt.coerceAtLeast(it.addedAt) }
                            FolderSortOrder.SIZE_DESC -> filesInCurrentDir.sortedByDescending { it.sizeBytes }
                            FolderSortOrder.TYPE -> filesInCurrentDir.sortedWith(compareBy({ !it.isVideo }, { it.title.lowercase() }))
                        }

                        val result = FolderContents(
                            currentPath = normalizedCurrent,
                            breadcrumbs = breadcrumbs,
                            subfolders = sortedFolders,
                            mediaFiles = sortedFiles,
                            isLoading = false,
                        )
                        memoryCache[cacheKey] = result
                        result
                    }
                }.collect { emit(it) }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = run {
                val initialMode = runCatching {
                    FolderDisplayMode.valueOf(userDataRepository.getCachedPreferences().library.foldersDisplayMode)
                }.getOrDefault(FolderDisplayMode.MEDIA_FOLDERS)
                memoryCache["$defaultRootPath:${initialMode.name}:${FolderMediaFilter.ALL.name}"]?.copy(isLoading = false)
                    ?: memoryCache["$defaultRootPath:${initialMode.name}:ALL"]?.copy(isLoading = false)
                    ?: getPreloadedFolderContents(
                        normalizedCurrent = defaultRootPath,
                        breadcrumbs = buildBreadcrumbs(defaultRootPath, defaultRootPath, initialMode),
                        isAtRoot = true,
                        mode = initialMode,
                    )
            },
        )

    private val navigationStack = mutableListOf<String>()

    private val _canNavigateUp = MutableStateFlow(false)
    val canNavigateUp: StateFlow<Boolean> = _canNavigateUp.asStateFlow()

    private fun updateCanNavigateUp() {
        val current = currentPathFlow.value
        _canNavigateUp.value = navigationStack.isNotEmpty() || (current != defaultRootPath && current != "/" && current != "/storage/emulated/0")
    }

    fun navigateTo(path: String) {
        val norm = normalizePath(path)
        if (norm != currentPathFlow.value) {
            navigationStack.add(currentPathFlow.value)
            currentPathFlow.value = norm
            updateCanNavigateUp()
        }
    }

    fun navigateUp(): Boolean {
        val res = if (navigationStack.isNotEmpty()) {
            currentPathFlow.value = navigationStack.removeAt(navigationStack.lastIndex)
            true
        } else {
            val current = currentPathFlow.value
            if (current != defaultRootPath && current != "/" && current != "/storage/emulated/0") {
                currentPathFlow.value = defaultRootPath
                true
            } else {
                false
            }
        }
        updateCanNavigateUp()
        return res
    }

    fun setSortOrder(order: FolderSortOrder) {
        viewModelScope.launch {
            userDataRepository.setSortOrder(order.name)
        }
    }

    fun setDisplayMode(mode: FolderDisplayMode) {
        viewModelScope.launch {
            userDataRepository.setFoldersDisplayMode(mode.name)
        }
    }

    fun toggleDisplayMode() {
        navigationStack.clear()
        val current = displayMode.value
        val next = if (current == FolderDisplayMode.MEDIA_FOLDERS) {
            FolderDisplayMode.FILE_TREE
        } else {
            FolderDisplayMode.MEDIA_FOLDERS
        }
        setDisplayMode(next)
        currentPathFlow.value = defaultRootPath
        updateCanNavigateUp()
    }

    fun setViewMode(mode: String) {
        viewModelScope.launch {
            userDataRepository.setFolderViewMode(mode)
        }
    }

    private fun normalizePath(path: String): String =
        path.trimEnd('/').ifBlank { "/" }

    private fun buildBreadcrumbs(currentPath: String, rootPath: String, mode: FolderDisplayMode): List<Breadcrumb> {
        if (mode == FolderDisplayMode.MEDIA_FOLDERS) {
            val rootCrumb = Breadcrumb("Media Folders", defaultRootPath)
            if (currentPath == defaultRootPath || currentPath == "/" || currentPath == "/storage/emulated/0") {
                return listOf(rootCrumb)
            }
            val folderName = File(currentPath).name.ifBlank { "Folder" }
            return listOf(rootCrumb, Breadcrumb(folderName, currentPath))
        }
        val crumbs = mutableListOf<Breadcrumb>()
        crumbs.add(Breadcrumb("All Folders", rootPath))

        if (currentPath == rootPath || !currentPath.startsWith(rootPath)) {
            return crumbs
        }

        val relative = currentPath.removePrefix(rootPath).trimStart('/')
        if (relative.isBlank()) return crumbs

        val segments = relative.split('/')
        var accumulated = rootPath
        for (segment in segments) {
            if (segment.isNotBlank()) {
                accumulated = "$accumulated/$segment"
                crumbs.add(Breadcrumb(segment, accumulated))
            }
        }
        return crumbs
    }
}

@Composable
fun FoldersRoute(
    fromThreeIcons: Boolean = false,
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: (String?) -> Unit = {},
    onStreamClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onScrollBarsVisibilityChanged: (Boolean) -> Unit = {},
    isActive: Boolean = true,
    modifier: Modifier = Modifier,
    viewModel: FoldersViewModel = hiltViewModel(),
) {
    val contents by viewModel.folderContents.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val displayMode by viewModel.displayMode.collectAsStateWithLifecycle()
    val mediaFilter by viewModel.mediaFilter.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val allMediaFolders by viewModel.allMediaFolders.collectAsStateWithLifecycle()
    val allMedia by viewModel.allMedia.collectAsStateWithLifecycle()
    val canNavigateUp by viewModel.canNavigateUp.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var pendingDeleteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.onConsentDeleteSuccess(pendingDeleteItems.map { it.id })
            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
        }
        pendingDeleteItems = emptyList()
    }

    BackHandler(enabled = canNavigateUp) {
        viewModel.navigateUp()
    }

    FoldersScreen(
        fromThreeIcons = fromThreeIcons,
        contents = contents,
        viewMode = viewMode,
        sortOrder = sortOrder,
        displayMode = displayMode,
        mediaFilter = mediaFilter,
        playlists = playlists,
        allMediaFolders = allMediaFolders,
        allMedia = allMedia,
        onNavigateTo = viewModel::navigateTo,
        onNavigateUp = {
            if (!viewModel.navigateUp()) {
                onBackClick()
            }
        },
        onViewModeChange = viewModel::setViewMode,
        onSortOrderChange = viewModel::setSortOrder,
        onDisplayModeChange = viewModel::setDisplayMode,
        onToggleDisplayMode = viewModel::toggleDisplayMode,
        onMediaFilterChange = viewModel::setMediaFilter,
        onMediaClick = onMediaClick,
        onPlayQueue = viewModel::playQueue,
        onSearchClick = onSearchClick,
        onStreamClick = onStreamClick,
        onSettingsClick = onSettingsClick,
        onSelectionModeActiveChanged = onSelectionModeActiveChanged,
        onAddToPlaylist = { playlist, item -> viewModel.addMediaToPlaylist(playlist.id, item.id) },
        onAddMultipleToPlaylist = { playlist, items ->
            viewModel.addMultipleToPlaylist(playlist.id, items.map { it.id })
        },
        onCreatePlaylistAndAdd = { name, items -> viewModel.createPlaylistWithMedia(name, items.map { it.id }) },
        onDeleteMediaItem = { item ->
            pendingDeleteItems = listOf(item)
            viewModel.deleteMediaItem(
                item = item,
                context = context,
                onConsentRequired = { consentLauncher.launch(it) },
                onComplete = {
                    pendingDeleteItems = emptyList()
                    Toast.makeText(context, "File deleted", Toast.LENGTH_SHORT).show()
                },
            )
        },
        onDeleteMediaItems = { items ->
            pendingDeleteItems = items
            viewModel.deleteMediaItems(
                items = items,
                context = context,
                onConsentRequired = { consentLauncher.launch(it) },
                onComplete = {
                    pendingDeleteItems = emptyList()
                    Toast.makeText(context, "Files deleted", Toast.LENGTH_SHORT).show()
                },
            )
        },
        onImportM3uItem = { item ->
            val file = java.io.File(item.path.ifBlank { item.uri.removePrefix("file://") })
            viewModel.importM3uFile(file) {
                Toast.makeText(context, "Imported playlist: ${item.title}", Toast.LENGTH_SHORT).show()
            }
        },
        onMediaDetailsClick = onMediaDetailsClick,
        onScrollBarsVisibilityChanged = onScrollBarsVisibilityChanged,
        isActive = isActive,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    fromThreeIcons: Boolean = false,
    contents: FolderContents,
    viewMode: String,
    sortOrder: FolderSortOrder,
    displayMode: FolderDisplayMode,
    mediaFilter: FolderMediaFilter,
    playlists: List<Playlist> = emptyList(),
    allMediaFolders: List<Folder> = emptyList(),
    allMedia: List<MediaItem> = emptyList(),
    isActive: Boolean = true,
    onNavigateTo: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onViewModeChange: (String) -> Unit,
    onSortOrderChange: (FolderSortOrder) -> Unit,
    onDisplayModeChange: (FolderDisplayMode) -> Unit,
    onToggleDisplayMode: () -> Unit,
    onMediaFilterChange: (FolderMediaFilter) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onPlayQueue: (List<MediaItem>, Int, Boolean) -> Unit = { _, _, _ -> },
    onSearchClick: (String?) -> Unit = {},
    onStreamClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onScrollBarsVisibilityChanged: (Boolean) -> Unit = {},
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onAddMultipleToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, List<MediaItem>) -> Unit = { _, _ -> },
    onDeleteMediaItem: (MediaItem) -> Unit = {},
    onDeleteMediaItems: (List<MediaItem>) -> Unit = {},
    onImportM3uItem: (MediaItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val foldersIconsOffsetX = remember(fromThreeIcons) {
        Animatable(if (fromThreeIcons) 48f else 0f)
    }
    LaunchedEffect(fromThreeIcons) {
        if (fromThreeIcons) {
            foldersIconsOffsetX.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = 260f, dampingRatio = Spring.DampingRatioNoBouncy),
            )
        }
    }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    val isAtTop by remember(viewMode) {
        derivedStateOf {
            if (viewMode == "LIST" || viewMode == "DETAILED") {
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            } else {
                gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
            }
        }
    }

    val isScrolled by remember(viewMode) {
        derivedStateOf {
            if (viewMode == "LIST" || viewMode == "DETAILED") {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
            } else {
                gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0
            }
        }
    }

    val isAtRoot = contents.breadcrumbs.size <= 1 || contents.currentPath == Environment.getExternalStorageDirectory().absolutePath

    var selectedItemIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var activeBottomSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var playlistTargetItem by remember { mutableStateOf<MediaItem?>(null) }
    var batchPlaylistTargetItems by remember { mutableStateOf<List<MediaItem>?>(null) }

    // Dialog state for Rename
    var renameDialogItem by remember { mutableStateOf<MediaItem?>(null) }
    var renameInputText by rememberSaveable { mutableStateOf("") }

    // Dialog state for M3U playlist import
    var m3uItemPendingImport by remember { mutableStateOf<MediaItem?>(null) }

    // Dialog state for Copy / Move destination picker
    var folderPickerMode by rememberSaveable { mutableStateOf<String?>(null) } // "COPY" or "MOVE"
    var folderPickerSelectedPath by rememberSaveable { mutableStateOf<String?>(null) }

    val isSelectionActive = selectedItemIds.isNotEmpty()
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val scrollDrivenState = rememberScrollDrivenBarState(
        forceVisible = isAtRoot || isAtTop || isSelectionActive || isSearchActive,
        onVisibilityChange = onScrollBarsVisibilityChanged,
    )

    LaunchedEffect(contents.currentPath) {
        gridState.scrollToItem(0)
        listState.scrollToItem(0)
        scrollDrivenState.showBars()
    }

    val configuration = LocalConfiguration.current
    val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    val gridColumns = when (viewMode) {
        "GRID_2" -> if (configuration.screenWidthDp >= 600) GridCells.Adaptive(minSize = 200.dp) else GridCells.Fixed(2)
        else -> if (isPortrait && configuration.screenWidthDp < 600) {
            GridCells.Fixed(3)
        } else {
            GridCells.Adaptive(minSize = 100.dp)
        }
    }

    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current
    var topAssemblyHeightPx by remember { mutableFloatStateOf(0f) }

    val isTopAssemblyVisible = scrollDrivenState.isBarsVisible || isSelectionActive || isSearchActive || searchQuery.isNotBlank() || isAtRoot
    val topAssemblyTranslationY by animateFloatAsState(
        targetValue = if (isTopAssemblyVisible) 0f else -topAssemblyHeightPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "foldersTopAssemblyTranslation",
    )

    val topContentPadding = if (topAssemblyHeightPx > 0f) with(density) { topAssemblyHeightPx.toDp() } else (statusBarTopDp + 116.dp)
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPaddingDp = 16.dp + LumioTheme.miniPlayerPadding + navBarInset + 120.dp

    val handleNavigateTo: (String) -> Unit = { path ->
        isSearchActive = false
        searchQuery = ""
        onNavigateTo(path)
    }

    val handleNavigateUp: () -> Unit = {
        isSearchActive = false
        searchQuery = ""
        onNavigateUp()
    }

    val displayedSubfolders = remember(contents.subfolders, isSearchActive, searchQuery) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            contents.subfolders.filter { it.name.contains(q, ignoreCase = true) }
        } else {
            contents.subfolders
        }
    }
    val displayedMediaFiles = remember(contents.mediaFiles, allMedia, isSearchActive, searchQuery, isAtRoot) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            val source = if (isAtRoot) allMedia else contents.mediaFiles
            source.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.path.substringAfterLast("/").contains(q, ignoreCase = true)
            }
        } else {
            contents.mediaFiles
        }
    }
    val displayedAllMediaFolders = remember(allMediaFolders, isSearchActive, searchQuery) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            allMediaFolders.filter { it.name.contains(q, ignoreCase = true) }
        } else {
            allMediaFolders
        }
    }

    androidx.compose.runtime.LaunchedEffect(isSelectionActive) {
        onSelectionModeActiveChanged(isSelectionActive)
    }

    BackHandler(enabled = isSelectionActive || isSearchActive) {
        if (isSelectionActive) {
            selectedItemIds = emptySet()
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        }
    }

    val handleItemClick: (MediaItem) -> Unit = { clickedItem ->
        if (selectedItemIds.isNotEmpty()) {
            selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
        } else if (clickedItem.path.endsWith(".m3u", ignoreCase = true) ||
            clickedItem.path.endsWith(".m3u8", ignoreCase = true) ||
            clickedItem.mimeType.contains("mpegurl")
        ) {
            m3uItemPendingImport = clickedItem
        } else {
            val sameType = if (clickedItem.isAudio) contents.mediaFiles.filter { it.isAudio } else contents.mediaFiles.filter { it.isVideo }
            val index = sameType.indexOfFirst { it.id == clickedItem.id }.coerceAtLeast(0)
            onPlayQueue(sameType, index, false)
            onMediaClick(clickedItem)
        }
    }

    val handleItemLongClick: (MediaItem) -> Unit = { clickedItem ->
        selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
    }

    var pendingRenameItem by remember { mutableStateOf<Pair<MediaItem, String>?>(null) }
    val renameConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val pending = pendingRenameItem
            if (pending != null) {
                coroutineScope.launch {
                    val res = FileOperationsHelper.renameMediaFile(context, pending.first, pending.second)
                    if (res is FileOperationResult.Success) {
                        Toast.makeText(context, "Renamed successfully", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        pendingRenameItem = null
    }

    // M3U Playlist Import Confirmation Dialog
    m3uItemPendingImport?.let { itemToImport ->
        AlertDialog(
            onDismissRequest = { m3uItemPendingImport = null },
            shape = LumioTheme.customShapes.cardLarge,
            title = {
                Text(
                    text = "Import Playlist",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                Text(
                    text = "Would you like to import \"${itemToImport.title}\" as a Lumio playlist?",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportM3uItem(itemToImport)
                        m3uItemPendingImport = null
                    },
                ) {
                    Text("Import", color = LumioTheme.colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { m3uItemPendingImport = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainerHigh,
        )
    }

    // Rename Dialog
    renameDialogItem?.let { itemToRename ->
        AlertDialog(
            onDismissRequest = { renameDialogItem = null },
            title = { Text(text = "Rename File", style = LumioTheme.typography.titleMedium) },
            text = {
                Column {
                    Text(
                        text = "Enter new name without extension:",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    OutlinedTextField(
                        value = renameInputText,
                        onValueChange = { renameInputText = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameInputText.trim()
                        if (trimmed.isNotBlank()) {
                            coroutineScope.launch {
                                val res = FileOperationsHelper.renameMediaFile(context, itemToRename, trimmed)
                                when (res) {
                                    is FileOperationResult.Success -> {
                                        Toast.makeText(context, "Renamed successfully", Toast.LENGTH_SHORT).show()
                                    }
                                    is FileOperationResult.RequiresConsent -> {
                                        pendingRenameItem = itemToRename to trimmed
                                        renameConsentLauncher.launch(res.intentSenderRequest)
                                    }
                                    is FileOperationResult.Error -> {
                                        Toast.makeText(context, "Rename failed: ${res.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            renameDialogItem = null
                            selectedItemIds = emptySet()
                        }
                    },
                ) {
                    Text("Rename", color = LumioTheme.colors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogItem = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    // Copy / Move Folder Picker Dialog
    folderPickerMode?.let { mode ->
        val candidateFolders = (allMediaFolders.ifEmpty { contents.subfolders })
            .filter { it.path.isNotBlank() && it.path != contents.currentPath }
        AlertDialog(
            onDismissRequest = {
                folderPickerMode = null
                folderPickerSelectedPath = null
            },
            title = {
                Text(
                    text = if (mode == "COPY") "Copy to Folder" else "Move to Folder",
                    style = LumioTheme.typography.titleMedium,
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Select destination folder:",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    if (candidateFolders.isEmpty()) {
                        Text(
                            text = "No destination folders found.",
                            style = LumioTheme.typography.bodyMedium,
                            color = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(240.dp)) {
                            items(candidateFolders, key = { it.path }, contentType = { "folder_picker_item" }) { folder ->
                                val isSelected = folderPickerSelectedPath == folder.path
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) LumioTheme.colors.primaryContainer else LumioTheme.colors.surfaceContainerLow)
                                        .clickable { folderPickerSelectedPath = folder.path }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = getFolderCategoryIcon(folder.name),
                                        contentDescription = null,
                                        tint = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = folder.name,
                                        style = LumioTheme.typography.bodyMedium,
                                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = folderPickerSelectedPath != null,
                    onClick = {
                        val targetDir = folderPickerSelectedPath
                        if (targetDir != null) {
                            val itemsToProcess = contents.mediaFiles.filter { it.id in selectedItemIds }
                            coroutineScope.launch {
                                val res = if (mode == "COPY") {
                                    FileOperationsHelper.copyMediaFiles(context, itemsToProcess, targetDir)
                                } else {
                                    FileOperationsHelper.moveMediaFiles(context, itemsToProcess, targetDir)
                                }
                                when (res) {
                                    is FileOperationResult.Success -> {
                                        Toast.makeText(context, "${if (mode == "COPY") "Copied" else "Moved"} successfully", Toast.LENGTH_SHORT).show()
                                    }
                                    is FileOperationResult.RequiresConsent -> {
                                        renameConsentLauncher.launch(res.intentSenderRequest)
                                    }
                                    is FileOperationResult.Error -> {
                                        Toast.makeText(context, "Operation failed: ${res.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            folderPickerMode = null
                            folderPickerSelectedPath = null
                            selectedItemIds = emptySet()
                        }
                    },
                ) {
                    Text(if (mode == "COPY") "Copy" else "Move", color = LumioTheme.colors.primary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        folderPickerMode = null
                        folderPickerSelectedPath = null
                    },
                ) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    batchPlaylistTargetItems?.let { targetItems ->
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onSelectPlaylist = { playlist ->
                onAddMultipleToPlaylist(playlist, targetItems)
                batchPlaylistTargetItems = null
                selectedItemIds = emptySet()
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistAndAdd(name, targetItems)
                batchPlaylistTargetItems = null
                selectedItemIds = emptySet()
            },
            onDismiss = { batchPlaylistTargetItems = null },
        )
    }

    playlistTargetItem?.let { target ->
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onSelectPlaylist = { playlist ->
                onAddToPlaylist(playlist, target)
                playlistTargetItem = null
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistAndAdd(name, listOf(target))
                playlistTargetItem = null
            },
            onDismiss = { playlistTargetItem = null },
        )
    }

    activeBottomSheetItem?.let { item ->
        MediaActionBottomSheet(
            mediaItem = item,
            onDismiss = { activeBottomSheetItem = null },
            onPlay = {
                activeBottomSheetItem = null
                onMediaClick(item)
            },
            onPlayAsAudio = if (!item.isAudio) {
                {
                    activeBottomSheetItem = null
                    val sameType = contents.mediaFiles.filter { it.isAudio }
                    val index = sameType.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                    onPlayQueue(sameType, index, false)
                    onMediaClick(item)
                }
            } else null,
            onShare = {
                activeBottomSheetItem = null
                shareMediaItems(context, listOf(item))
            },
            onAddToPlaylist = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                playlistTargetItem = target
            },
            onRename = {
                activeBottomSheetItem = null
                renameDialogItem = item
                renameInputText = item.title
            },
            onOpenWith = {
                activeBottomSheetItem = null
                org.lumio.core.platform.storage.FileOperationsHelper.openMediaWith(context, item)
            },
            onDetails = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                if (target != null) onMediaDetailsClick(target)
            },
            onDelete = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                if (target != null) onDeleteMediaItem(target)
            },
        )
    }

    var showSortSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = sheetState,
            containerColor = LumioTheme.colors.surfaceContainer,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.4f)),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Folder View Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Folder View",
                        style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LumioTheme.colors.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            FolderDisplayMode.MEDIA_FOLDERS to Icons.Default.FolderShared,
                            FolderDisplayMode.FILE_TREE to Icons.Default.Folder,
                        ).forEach { (mode, icon) ->
                            val isSelected = displayMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onDisplayModeChange(mode) },
                                color = if (isSelected) LumioTheme.colors.primaryContainer else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = mode.label,
                                        style = LumioTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Layout Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Layout",
                        style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LumioTheme.colors.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            Triple("GRID", "3", Icons.Default.GridView),
                            Triple("GRID_2", "2", Icons.Default.GridView),
                            Triple("LIST", "List", Icons.AutoMirrored.Filled.ViewList),
                            Triple("DETAILED", "Cards", Icons.Default.ViewStream),
                        ).forEach { (modeKey, label, icon) ->
                            val isSelected = viewMode == modeKey
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onViewModeChange(modeKey) },
                                color = if (isSelected) LumioTheme.colors.primaryContainer else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = LumioTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f), thickness = 0.5.dp)

                // Sort Files By Section
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Sort Files By",
                        style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    FolderSortOrder.values().forEach { order ->
                        val isSelected = sortOrder == order
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSortOrderChange(order)
                                    showSortSheet = false
                                }
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = order.label,
                                style = LumioTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val topBarTitle = if (isAtRoot) {
        if (displayMode == FolderDisplayMode.MEDIA_FOLDERS) "Media Folders" else "Storage Tree"
    } else {
        contents.breadcrumbs.lastOrNull()?.name ?: "Files"
    }

    val totalItems = displayedSubfolders.size + displayedMediaFiles.size
    val folderSectionTitle = if (contents.breadcrumbs.size <= 1 && displayMode == FolderDisplayMode.MEDIA_FOLDERS) {
        "Media Folders (${displayedSubfolders.size})"
    } else {
        "Folders (${displayedSubfolders.size})"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollDrivenState.nestedScrollConnection),
    ) {
        // Layer 1: Content
        if (contents.isLoading) {
            FoldersSkeleton(
                viewMode = viewMode,
                modifier = Modifier.padding(top = topContentPadding),
            )
        } else if (totalItems == 0) {
            val emptyDesc = if (isSearchActive && searchQuery.isNotBlank()) "No files or folders matching '$searchQuery'" else "No playable media files found in this location."
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyState(
                    title = if (isSearchActive && searchQuery.isNotBlank()) "No results found" else "No files found",
                    description = emptyDesc,
                )
                if (isSearchActive && searchQuery.isNotBlank()) {
                    OpenInFullSearchFooter(searchQuery = searchQuery, onClick = { onSearchClick(searchQuery) })
                }
            }
        } else {
            when (viewMode) {
                "LIST" -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = topContentPadding, bottom = listBottomPaddingDp),
                    ) {
                        if (isSearchActive && searchQuery.isNotBlank() && displayedSubfolders.isNotEmpty()) {
                            item(contentType = "section_header") {
                                SectionHeader(title = "Matching Folders (${displayedSubfolders.size})")
                            }
                        }
                        if (displayedSubfolders.isNotEmpty()) {
                            items(displayedSubfolders, key = { "f_${it.path}" }, contentType = { "folder_item" }) { folder ->
                                FolderListItem(
                                    folder = folder,
                                    onClick = { handleNavigateTo(it.path) },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }

                        if (displayedMediaFiles.isNotEmpty()) {
                            if (isSearchActive && searchQuery.isNotBlank()) {
                                item(contentType = "section_header") {
                                    SectionHeader(title = "Matching Files (${displayedMediaFiles.size})")
                                }
                            } else if (isAtRoot) {
                                item(contentType = "section_header") {
                                    SectionHeader(title = "Media Files (${displayedMediaFiles.size})")
                                }
                            } else if (displayedSubfolders.isNotEmpty()) {
                                item(contentType = "section_header") {
                                    SectionHeader(title = "Files (${displayedMediaFiles.size})")
                                }
                            }
                            items(displayedMediaFiles, key = { "m_${it.path}" }, contentType = { "media_item" }) { item ->
                                MediaListItem(
                                    mediaItem = item,
                                    onClick = handleItemClick,
                                    onLongClick = handleItemLongClick,
                                    isSelected = item.id in selectedItemIds,
                                    onMoreClick = { activeBottomSheetItem = item },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }

                        if (isSearchActive && searchQuery.isNotBlank()) {
                            item(contentType = "search_footer") {
                                OpenInFullSearchFooter(searchQuery = searchQuery, onClick = { onSearchClick(searchQuery) })
                            }
                        }
                    }
                }
                "DETAILED" -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = topContentPadding, bottom = listBottomPaddingDp),
                    ) {
                        if (isSearchActive && searchQuery.isNotBlank() && displayedSubfolders.isNotEmpty()) {
                            item(contentType = "section_header") {
                                SectionHeader(title = "Matching Folders (${displayedSubfolders.size})")
                            }
                        }
                        if (displayedSubfolders.isNotEmpty()) {
                            items(displayedSubfolders, key = { "f_${it.path}" }, contentType = { "folder_detailed_item" }) { folder ->
                                FolderDetailedListItem(
                                    folder = folder,
                                    onClick = { handleNavigateTo(it.path) },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }

                        if (displayedMediaFiles.isNotEmpty()) {
                            if (isSearchActive && searchQuery.isNotBlank()) {
                                item(contentType = "section_header") {
                                    SectionHeader(title = "Matching Files (${displayedMediaFiles.size})")
                                }
                            } else if (isAtRoot) {
                                item(contentType = "section_header") {
                                    SectionHeader(title = "Media Files (${displayedMediaFiles.size})")
                                }
                            } else if (displayedSubfolders.isNotEmpty()) {
                                item(contentType = "section_header") {
                                    SectionHeader(title = "Files (${displayedMediaFiles.size})")
                                }
                            }
                            items(displayedMediaFiles, key = { "m_${it.path}" }, contentType = { "media_detailed_item" }) { item ->
                                MediaDetailedListItem(
                                    mediaItem = item,
                                    onClick = handleItemClick,
                                    onLongClick = handleItemLongClick,
                                    isSelected = item.id in selectedItemIds,
                                    onMoreClick = { activeBottomSheetItem = item },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }

                        if (isSearchActive && searchQuery.isNotBlank()) {
                            item(contentType = "search_footer") {
                                OpenInFullSearchFooter(searchQuery = searchQuery, onClick = { onSearchClick(searchQuery) })
                            }
                        }
                    }
                }
                else -> {
                    val isFolderMediaGrid = !isAtRoot && displayedSubfolders.isEmpty()
                    val gridCells = when {
                        viewMode == "GRID_2" -> if (configuration.screenWidthDp >= 600) GridCells.Adaptive(minSize = 200.dp) else GridCells.Fixed(2)
                        isFolderMediaGrid -> GridCells.Fixed(3)
                        else -> if (isPortrait && configuration.screenWidthDp < 600) {
                            GridCells.Fixed(3)
                        } else {
                            GridCells.Adaptive(minSize = 140.dp)
                        }
                    }
                    val gridPadding = when {
                        viewMode == "GRID_2" -> PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = topContentPadding + 8.dp,
                            bottom = listBottomPaddingDp,
                        )
                        isFolderMediaGrid -> PaddingValues(
                            top = topContentPadding + 2.dp,
                            bottom = listBottomPaddingDp,
                        )
                        else -> PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = topContentPadding + 8.dp,
                            bottom = listBottomPaddingDp,
                        )
                    }
                    val horizontalSpacing = when {
                        viewMode == "GRID_2" -> 6.dp
                        isFolderMediaGrid -> 1.dp
                        else -> 6.dp
                    }
                    val verticalSpacing = when {
                        viewMode == "GRID_2" -> 6.dp
                        isFolderMediaGrid -> 1.dp
                        else -> 8.dp
                    }
                    val folderIconSize = when {
                        viewMode == "GRID_2" -> 108.dp
                        !isPortrait || configuration.screenWidthDp >= 600 -> 104.dp
                        else -> 88.dp
                    }
                    LazyVerticalGrid(
                        columns = gridCells,
                        state = gridState,
                        contentPadding = gridPadding,
                        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (isSearchActive && searchQuery.isNotBlank() && displayedSubfolders.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, contentType = "section_header") {
                                SectionHeader(title = "Matching Folders (${displayedSubfolders.size})")
                            }
                        }
                        if (displayedSubfolders.isNotEmpty()) {
                            items(displayedSubfolders, key = { "f_${it.path}" }, contentType = { "folder_card" }) { folder ->
                                FolderCard(
                                    folder = folder,
                                    onClick = { handleNavigateTo(it.path) },
                                    iconSize = folderIconSize,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        if (displayedMediaFiles.isNotEmpty()) {
                            if (isSearchActive && searchQuery.isNotBlank()) {
                                item(span = { GridItemSpan(maxLineSpan) }, contentType = "section_header") {
                                    SectionHeader(title = "Matching Files (${displayedMediaFiles.size})")
                                }
                            } else if (isAtRoot) {
                                item(span = { GridItemSpan(maxLineSpan) }, contentType = "section_header") {
                                    SectionHeader(title = "Media Files (${displayedMediaFiles.size})")
                                }
                            } else if (displayedSubfolders.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, contentType = "section_header") {
                                    SectionHeader(title = "Files (${displayedMediaFiles.size})")
                                }
                            }
                            items(displayedMediaFiles, key = { "m_${it.path}" }, contentType = { "media_card" }) { item ->
                                val cardFormat = when {
                                    item.isAudio -> CardFormat.POSTER
                                    viewMode == "GRID_2" -> CardFormat.LANDSCAPE
                                    else -> CardFormat.SQUARE
                                }
                                MediaCard(
                                    mediaItem = item,
                                    onClick = handleItemClick,
                                    onLongClick = handleItemLongClick,
                                    isSelected = item.id in selectedItemIds,
                                    format = cardFormat,
                                    onMoreClick = { activeBottomSheetItem = item },
                                )
                            }
                        }

                        if (isSearchActive && searchQuery.isNotBlank()) {
                            item(span = { GridItemSpan(maxLineSpan) }, contentType = "search_footer") {
                                OpenInFullSearchFooter(searchQuery = searchQuery, onClick = { onSearchClick(searchQuery) })
                            }
                        }
                    }
                }
            }
        }

        // Layer 2: Top assembly overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = topAssemblyTranslationY }
                .background(LumioTheme.colors.background)
                .onGloballyPositioned { coordinates ->
                    if (coordinates.size.height > 0) {
                        topAssemblyHeightPx = coordinates.size.height.toFloat()
                    }
                },
        ) {
            if (isSelectionActive) {
                MultiSelectTopBar(
                    selectedCount = selectedItemIds.size,
                    totalCount = contents.mediaFiles.size,
                    onClearSelection = { selectedItemIds = emptySet() },
                    onToggleSelectAll = {
                        selectedItemIds = if (selectedItemIds.size == contents.mediaFiles.size) {
                            emptySet()
                        } else {
                            contents.mediaFiles.map { it.id }.toSet()
                        }
                    },
                    onShare = {
                        val selected = contents.mediaFiles.filter { it.id in selectedItemIds }
                        shareMediaItems(context, selected)
                        selectedItemIds = emptySet()
                    },
                    onAddToPlaylist = {
                        batchPlaylistTargetItems = contents.mediaFiles.filter { it.id in selectedItemIds }
                    },
                    onDelete = {
                        val selected = contents.mediaFiles.filter { it.id in selectedItemIds }
                        onDeleteMediaItems(selected)
                        selectedItemIds = emptySet()
                    },
                )
            } else {
                val folderStatsSubtitle = if (isAtRoot) {
                    val count = contents.subfolders.size
                    if (displayMode == FolderDisplayMode.MEDIA_FOLDERS) "$count folders" else "$count root folders"
                } else {
                    "${contents.mediaFiles.size} items"
                }
                LumioTopBar(
                    title = topBarTitle,
                    subtitle = folderStatsSubtitle,
                    onBackClick = if (isSearchActive) {
                        {
                            isSearchActive = false
                            searchQuery = ""
                        }
                    } else if (!isAtRoot) {
                        handleNavigateUp
                    } else null,
                    isSearchActive = isSearchActive,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onSearchActiveChange = { isSearchActive = it },
                    searchPlaceholder = "Search files...",
                    onSearchImeAction = {
                        if (searchQuery.isNotBlank()) {
                            onSearchClick(searchQuery)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onStreamClick,
                            modifier = Modifier.offset { IntOffset(foldersIconsOffsetX.value.dp.roundToPx(), 0) },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Network Streams",
                                tint = LumioTheme.colors.onSurface,
                            )
                        }

                        IconButton(
                            onClick = { isSearchActive = true },
                            modifier = Modifier.offset { IntOffset(foldersIconsOffsetX.value.dp.roundToPx(), 0) },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Files",
                                tint = LumioTheme.colors.onSurface,
                            )
                        }

                        // Folder Mode Toggle Button (Media Folders vs Storage Tree)
                        IconButton(
                            onClick = onToggleDisplayMode,
                            modifier = Modifier.offset { IntOffset(foldersIconsOffsetX.value.dp.roundToPx(), 0) },
                        ) {
                            Icon(
                                imageVector = if (displayMode == FolderDisplayMode.MEDIA_FOLDERS) Icons.Default.FolderShared else Icons.Default.Folder,
                                contentDescription = if (displayMode == FolderDisplayMode.MEDIA_FOLDERS) "Switch to Storage Tree" else "Switch to Media Folders",
                                tint = if (displayMode == FolderDisplayMode.MEDIA_FOLDERS) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                        }

                        // Consolidated View & Sort Menu
                        AnimatedVisibility(
                            visible = isActive,
                            enter = slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                            exit = slideOutHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeOut(),
                        ) {
                            IconButton(onClick = { showSortSheet = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "View & Sort Options",
                                    tint = LumioTheme.colors.onSurface,
                                )
                            }
                        }
                    },
                )
            }

            // Media Filter Segmented Control: [ All | Videos | Audio ]
            LumioSegmentedControl(
                items = FolderMediaFilter.values().toList(),
                selectedItem = mediaFilter,
                onItemSelected = onMediaFilterChange,
                itemLabel = { it.label },
                modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp),
            )

            // Breadcrumb Navigation Bar (shown only when in Directory Tree mode)
            if (!isAtRoot && displayMode == FolderDisplayMode.FILE_TREE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LumioTheme.colors.surfaceContainerLow)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    contents.breadcrumbs.forEachIndexed { index, crumb ->
                        val isLast = index == contents.breadcrumbs.size - 1
                        Text(
                            text = crumb.name,
                            style = LumioTheme.typography.labelMedium.copy(
                                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (isLast) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(enabled = !isLast) { handleNavigateTo(crumb.path) }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        if (!isLast) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = LumioTheme.colors.outlineVariant,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(10.dp),
                            )
                        }
                    }
                }
            }
        }

        // Layer 3: TranslucentStatusBarScrim pinned at TopCenter
        TranslucentStatusBarScrim(
            isScrolled = isScrolled,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Bottom selection action bar smoothly replacing bottom nav
        AnimatedVisibility(
            visible = selectedItemIds.isNotEmpty(),
            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            LumioSelectionBottomBar(
                selectedCount = selectedItemIds.size,
                onRename = {
                    val singleItem = contents.mediaFiles.firstOrNull { it.id in selectedItemIds }
                    if (singleItem != null) {
                        val srcFile = File(singleItem.path.ifBlank { singleItem.uri })
                        renameInputText = if (srcFile.nameWithoutExtension.isNotBlank()) srcFile.nameWithoutExtension else singleItem.title
                        renameDialogItem = singleItem
                    }
                },
                onCopy = {
                    folderPickerSelectedPath = null
                    folderPickerMode = "COPY"
                },
                onMove = {
                    folderPickerSelectedPath = null
                    folderPickerMode = "MOVE"
                },
                onShare = {
                    val selected = contents.mediaFiles.filter { it.id in selectedItemIds }
                    shareMediaItems(context, selected)
                    selectedItemIds = emptySet()
                },
                onAddToPlaylist = {
                    batchPlaylistTargetItems = contents.mediaFiles.filter { it.id in selectedItemIds }
                },
                onDelete = {
                    val selected = contents.mediaFiles.filter { it.id in selectedItemIds }
                    onDeleteMediaItems(selected)
                    selectedItemIds = emptySet()
                },
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = LumioTheme.colors.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun OpenInFullSearchFooter(searchQuery: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = LumioTheme.colors.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 8.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Search for \"$searchQuery\" in all media files",
                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = LumioTheme.colors.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
