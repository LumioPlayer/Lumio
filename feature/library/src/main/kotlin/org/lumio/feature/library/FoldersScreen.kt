package org.lumio.feature.library

import android.os.Environment
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.FolderCard
import org.lumio.core.designsystem.component.card.FolderDetailedListItem
import org.lumio.core.designsystem.component.card.FolderListItem
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.FoldersSkeleton
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import java.io.File
import javax.inject.Inject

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

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    private val defaultRootPath = Environment.getExternalStorageDirectory().absolutePath

    private val currentPathFlow = MutableStateFlow(defaultRootPath)
    private val sortOrderFlow = MutableStateFlow(FolderSortOrder.NAME_ASC)

    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.viewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = "GRID",
        )

    val sortOrder: StateFlow<FolderSortOrder> = sortOrderFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FolderSortOrder.NAME_ASC,
    )

    companion object {
        private val memoryCache = java.util.concurrent.ConcurrentHashMap<String, FolderContents>()
    }

    val folderContents: StateFlow<FolderContents> = currentPathFlow.flatMapLatest { currentPath ->
        val normalizedCurrent = normalizePath(currentPath)
        val breadcrumbs = buildBreadcrumbs(normalizedCurrent, defaultRootPath)
        val cached = memoryCache[normalizedCurrent]
        flow {
            if (cached != null) {
                emit(cached.copy(breadcrumbs = breadcrumbs, isLoading = false))
            } else {
                emit(
                    FolderContents(
                        currentPath = normalizedCurrent,
                        breadcrumbs = breadcrumbs,
                        subfolders = emptyList(),
                        mediaFiles = emptyList(),
                        isLoading = true,
                    )
                )
            }

            combine(
                mediaRepository.getAllMedia(),
                sortOrderFlow,
            ) { allMedia, sort ->
                withContext(Dispatchers.IO) {
                    val currentDir = File(normalizedCurrent)

                    // 2. Discover subfolders & files from MediaStore + File system
                    val subfolderMap = mutableMapOf<String, Folder>()
                    val filesInCurrentDir = mutableListOf<MediaItem>()

                    // A. Index from database
                    for (item in allMedia) {
                        val itemPath = item.path.ifBlank { item.uri }
                        if (itemPath.startsWith(normalizedCurrent)) {
                            val rel = itemPath.removePrefix(normalizedCurrent).removePrefix("/")
                            val slashIdx = rel.indexOf('/')
                            if (slashIdx != -1) {
                                // Belongs to a child subdirectory
                                val subfolderName = rel.substring(0, slashIdx)
                                val subfolderPath = "$normalizedCurrent/$subfolderName"
                                val existing = subfolderMap[subfolderPath]
                                if (existing == null) {
                                    subfolderMap[subfolderPath] = Folder(
                                        id = subfolderPath,
                                        name = subfolderName,
                                        path = subfolderPath,
                                        uri = subfolderPath,
                                        itemCount = 1,
                                        totalSizeBytes = item.sizeBytes,
                                    )
                                } else {
                                    subfolderMap[subfolderPath] = existing.copy(
                                        itemCount = existing.itemCount + 1,
                                        totalSizeBytes = existing.totalSizeBytes + item.sizeBytes,
                                    )
                                }
                            } else if (rel.isNotEmpty()) {
                                // Directly in current directory
                                filesInCurrentDir.add(item)
                            }
                        }
                    }

                    // B. Augment with physical filesystem if readable
                    try {
                        if (currentDir.exists() && currentDir.canRead()) {
                            val fsFiles = currentDir.listFiles()
                            if (fsFiles != null) {
                                for (file in fsFiles) {
                                    if (file.isDirectory && !file.name.startsWith(".") && !file.name.startsWith("Android")) {
                                        val subPath = file.absolutePath
                                        if (!subfolderMap.containsKey(subPath)) {
                                            // Only add if it contains supported media files
                                            val directMedia = file.listFiles()?.filter { it.isFile && isSupportedMediaExtension(it.extension) } ?: emptyList()
                                            if (directMedia.isNotEmpty()) {
                                                subfolderMap[subPath] = Folder(
                                                    id = subPath,
                                                    name = file.name,
                                                    path = subPath,
                                                    uri = subPath,
                                                    itemCount = directMedia.size,
                                                    totalSizeBytes = directMedia.sumOf { it.length() },
                                                )
                                            }
                                        }
                                    } else if (file.isFile && isSupportedMediaExtension(file.extension)) {
                                        if (filesInCurrentDir.none { it.path == file.absolutePath }) {
                                            filesInCurrentDir.add(
                                                MediaItem(
                                                    id = file.absolutePath,
                                                    title = file.nameWithoutExtension,
                                                    path = file.absolutePath,
                                                    uri = "file://${file.absolutePath}",
                                                    sizeBytes = file.length(),
                                                    modifiedAt = file.lastModified(),
                                                    mimeType = guessMimeType(file.extension),
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // Ignore filesystem read restrictions and rely on database
                    }

                    // 3. Filter out any folders with 0 playable media files
                    val activeFolders = subfolderMap.values.filter { it.itemCount > 0 }

                    val sortedFolders = when (sort) {
                        FolderSortOrder.NAME_ASC -> activeFolders.sortedBy { it.name.lowercase() }
                        FolderSortOrder.NAME_DESC -> activeFolders.sortedByDescending { it.name.lowercase() }
                        FolderSortOrder.DATE_DESC -> activeFolders.sortedByDescending { File(it.path).lastModified() }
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
                    memoryCache[normalizedCurrent] = result
                    result
                }
            }.collect { emit(it) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = memoryCache[defaultRootPath]?.copy(isLoading = false) ?: FolderContents(
            currentPath = defaultRootPath,
            breadcrumbs = listOf(Breadcrumb("Internal Storage", defaultRootPath)),
            subfolders = emptyList(),
            mediaFiles = emptyList(),
            isLoading = true,
        ),
    )

    fun navigateTo(path: String) {
        currentPathFlow.value = normalizePath(path)
    }

    fun navigateUp(): Boolean {
        val current = currentPathFlow.value
        val parent = File(current).parentFile
        if (parent != null && current != defaultRootPath && current != "/" && current != "/storage/emulated/0") {
            currentPathFlow.value = normalizePath(parent.absolutePath)
            return true
        }
        return false
    }

    fun setSortOrder(order: FolderSortOrder) {
        sortOrderFlow.value = order
    }

    fun setViewMode(mode: String) {
        viewModelScope.launch {
            userDataRepository.setViewMode(mode)
        }
    }

    private fun normalizePath(path: String): String =
        path.trimEnd('/').ifBlank { "/" }

    private fun buildBreadcrumbs(currentPath: String, rootPath: String): List<Breadcrumb> {
        val crumbs = mutableListOf<Breadcrumb>()
        crumbs.add(Breadcrumb("Internal Storage", rootPath))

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

    private fun isSupportedMediaExtension(ext: String): Boolean {
        return ext.lowercase() in setOf(
            "mp4", "mkv", "webm", "avi", "mov", "flv", "3gp", "ts",
            "mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma",
        )
    }

    private fun guessMimeType(ext: String): String {
        return when (ext.lowercase()) {
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "m4a", "aac" -> "audio/mp4"
            "ogg", "opus" -> "audio/ogg"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            else -> "video/mp4"
        }
    }
}

@Composable
fun FoldersRoute(
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: FoldersViewModel = hiltViewModel(),
) {
    val contents by viewModel.folderContents.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()

    BackHandler {
        if (!viewModel.navigateUp()) {
            onBackClick()
        }
    }

    FoldersScreen(
        contents = contents,
        viewMode = viewMode,
        sortOrder = sortOrder,
        onNavigateTo = viewModel::navigateTo,
        onNavigateUp = {
            if (!viewModel.navigateUp()) {
                onBackClick()
            }
        },
        onViewModeChange = viewModel::setViewMode,
        onSortOrderChange = viewModel::setSortOrder,
        onMediaClick = onMediaClick,
        onSettingsClick = onSettingsClick,
        modifier = modifier,
    )
}

@Composable
fun FoldersScreen(
    contents: FolderContents,
    viewMode: String,
    sortOrder: FolderSortOrder,
    onNavigateTo: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onViewModeChange: (String) -> Unit,
    onSortOrderChange: (FolderSortOrder) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showSortDialog by remember { mutableStateOf(false) }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text(text = "Sort Files By", style = LumioTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (order in FolderSortOrder.values()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSortOrderChange(order)
                                    showSortDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = order.label,
                                style = LumioTheme.typography.bodyLarge,
                                color = if (sortOrder == order) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                            if (sortOrder == order) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text("Close", color = LumioTheme.colors.primary)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(
            title = "Files",
            onBackClick = if (contents.breadcrumbs.size > 1) onNavigateUp else null,
            actions = {
                // View Mode Toggle Button
                IconButton(
                    onClick = {
                        val nextMode = when (viewMode) {
                            "GRID" -> "LIST"
                            "LIST" -> "DETAILED"
                            else -> "GRID"
                        }
                        onViewModeChange(nextMode)
                    },
                ) {
                    val icon = when (viewMode) {
                        "LIST" -> Icons.AutoMirrored.Filled.ViewList
                        "DETAILED" -> Icons.Default.ViewStream
                        else -> Icons.Default.GridView
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "View Mode",
                        tint = LumioTheme.colors.onSurface,
                    )
                }

                // Sort Button
                IconButton(onClick = { showSortDialog = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sort",
                        tint = LumioTheme.colors.onSurface,
                    )
                }

                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
            },
        )

        // Breadcrumb Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LumioTheme.colors.surfaceContainerLow)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                        .clickable(enabled = !isLast) { onNavigateTo(crumb.path) }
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

        val totalItems = contents.subfolders.size + contents.mediaFiles.size

        if (contents.isLoading) {
            FoldersSkeleton(viewMode = viewMode)
        } else if (totalItems == 0) {
            EmptyState(
                title = "No files found",
                description = "No playable media files found in this location.",
            )
        } else {
            when (viewMode) {
                "LIST" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 168.dp),
                    ) {
                        if (contents.subfolders.isNotEmpty()) {
                            item(contentType = "section_header") {
                                SectionHeader(title = "Folders (${contents.subfolders.size})")
                            }
                            items(contents.subfolders, key = { "f_${it.path}" }, contentType = { "folder_item" }) { folder ->
                                FolderListItem(
                                    folder = folder,
                                    onClick = { onNavigateTo(it.path) },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }

                        if (contents.mediaFiles.isNotEmpty()) {
                            item(contentType = "section_header") {
                                SectionHeader(title = "Media Files (${contents.mediaFiles.size})")
                            }
                            items(contents.mediaFiles, key = { "m_${it.path}" }, contentType = { "media_item" }) { item ->
                                MediaListItem(
                                    mediaItem = item,
                                    onClick = onMediaClick,
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                }
                "DETAILED" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 168.dp),
                    ) {
                        if (contents.subfolders.isNotEmpty()) {
                            item(contentType = "section_header") {
                                SectionHeader(title = "Folders (${contents.subfolders.size})")
                            }
                            items(contents.subfolders, key = { "f_${it.path}" }, contentType = { "folder_detailed_item" }) { folder ->
                                FolderDetailedListItem(
                                    folder = folder,
                                    onClick = { onNavigateTo(it.path) },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }

                        if (contents.mediaFiles.isNotEmpty()) {
                            item(contentType = "section_header") {
                                SectionHeader(title = "Media Files (${contents.mediaFiles.size})")
                            }
                            items(contents.mediaFiles, key = { "m_${it.path}" }, contentType = { "media_detailed_item" }) { item ->
                                MediaDetailedListItem(
                                    mediaItem = item,
                                    onClick = onMediaClick,
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = LumioTheme.spacing.marginMobile,
                            bottom = 168.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (contents.subfolders.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, contentType = "section_header") {
                                SectionHeader(title = "Folders (${contents.subfolders.size})")
                            }
                            items(contents.subfolders, key = { "f_${it.path}" }, contentType = { "folder_card" }) { folder ->
                                FolderCard(
                                    folder = folder,
                                    onClick = { onNavigateTo(it.path) },
                                )
                            }
                        }

                        if (contents.mediaFiles.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, contentType = "section_header") {
                                SectionHeader(title = "Media Files (${contents.mediaFiles.size})")
                            }
                            items(contents.mediaFiles, key = { "m_${it.path}" }, contentType = { "media_card" }) { item ->
                                MediaCard(
                                    mediaItem = item,
                                    onClick = onMediaClick,
                                    format = if (item.isAudio) CardFormat.POSTER else CardFormat.LANDSCAPE,
                                )
                            }
                        }
                    }
                }
            }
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
