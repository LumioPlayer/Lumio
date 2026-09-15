package org.lumio.feature.library

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.MediaCardSkeleton
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.data.repository.MediaRepository
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FolderViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val folderIdFlow = MutableStateFlow(savedStateHandle.get<String>("folderId") ?: "")

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val items: StateFlow<List<MediaItem>> = folderIdFlow.flatMapLatest { id ->
        _isLoading.value = true
        (if (id.isBlank()) mediaRepository.getAllMedia() else mediaRepository.getMediaByFolder(id))
            .onEach { _isLoading.value = false }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun setFolderId(id: String) {
        if (id.isNotBlank()) folderIdFlow.value = id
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
                    mediaRepository.deleteMediaItem(item.id)
                    onComplete()
                }
            }
        }
    }

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItem(itemId)
        }
    }
}

@Composable
fun FolderRoute(
    folderId: String,
    folderTitle: String,
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FolderViewModel = hiltViewModel(),
) {
    LaunchedEffect(folderId) {
        viewModel.setFolderId(folderId)
    }

    val items by viewModel.items.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var itemPendingConsentDelete by remember { mutableStateOf<String?>(null) }
    var itemToDelete by remember { mutableStateOf<MediaItem?>(null) }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            itemPendingConsentDelete?.let { id ->
                viewModel.onConsentDeleteSuccess(id)
                Toast.makeText(context, "File deleted", Toast.LENGTH_SHORT).show()
            }
        }
        itemPendingConsentDelete = null
    }

    val executeDeleteMedia = {
        val item = itemToDelete
        itemToDelete = null
        if (item != null) {
            viewModel.deleteMediaItem(
                item = item,
                context = context,
                onConsentRequired = { request ->
                    itemPendingConsentDelete = item.id
                    deleteConsentLauncher.launch(request)
                },
                onComplete = {
                    Toast.makeText(context, "File deleted", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

    if (itemToDelete != null) {
        val item = itemToDelete
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = {
                Text(
                    text = "Delete file?",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${item?.title ?: "this file"}\" from your device? This action cannot be undone.",
                    style = LumioTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = executeDeleteMedia,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.error,
                        contentColor = LumioTheme.colors.onError,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    FolderScreen(
        folderTitle = folderTitle,
        items = items,
        isLoading = isLoading,
        onMediaClick = onMediaClick,
        onDeleteMedia = { itemToDelete = it },
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun FolderScreen(
    folderTitle: String,
    items: List<MediaItem>,
    isLoading: Boolean,
    onMediaClick: (MediaItem) -> Unit,
    onDeleteMedia: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var actionSheetItem by remember { mutableStateOf<MediaItem?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(
            title = folderTitle,
            subtitle = if (isLoading) "Loading..." else "${items.size} items",
            onBackClick = onBackClick,
        )

        if (isLoading) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(
                    start = LumioTheme.spacing.marginMobile,
                    end = LumioTheme.spacing.marginMobile,
                    top = 4.dp,
                    bottom = 168.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
            ) {
                items(8) {
                    MediaCardSkeleton(format = CardFormat.LANDSCAPE)
                }
            }
        } else if (items.isEmpty()) {
            EmptyState(
                title = "Folder is empty",
                description = "No playable media files found in this folder.",
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(
                    start = LumioTheme.spacing.marginMobile,
                    end = LumioTheme.spacing.marginMobile,
                    top = 4.dp,
                    bottom = 168.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
            ) {
                items(items, key = { it.id }) { item ->
                    MediaCard(
                        mediaItem = item,
                        onClick = onMediaClick,
                        onLongClick = { actionSheetItem = it },
                        format = CardFormat.LANDSCAPE,
                    )
                }
            }
        }
    }

    actionSheetItem?.let { item ->
        MediaActionBottomSheet(
            mediaItem = item,
            onDismiss = { actionSheetItem = null },
            onPlay = { onMediaClick(item) },
            onDetails = { },
            onDelete = { onDeleteMedia(item) },
        )
    }
}
