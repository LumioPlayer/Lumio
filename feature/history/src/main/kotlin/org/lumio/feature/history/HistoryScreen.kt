package org.lumio.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.repository.MediaRepository
import javax.inject.Inject

data class HistoryUiState(
    val items: List<MediaItem> = emptyList(),
    val positions: Map<String, PlaybackPosition> = emptyMap(),
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        mediaRepository.getWatchHistory(),
        mediaRepository.getAllPlaybackPositions(),
    ) { items, positions ->
        HistoryUiState(items = items, positions = positions)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun clearHistory() {
        viewModelScope.launch {
            mediaRepository.clearWatchHistory()
        }
    }
}

@Composable
fun HistoryRoute(
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HistoryScreen(
        uiState = uiState,
        onMediaClick = onMediaClick,
        onClearHistory = viewModel::clearHistory,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onMediaClick: (MediaItem) -> Unit,
    onClearHistory: () -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        LumioTopBar(
            title = "Watch History",
            onBackClick = onBackClick,
            actions = {
                if (uiState.items.isNotEmpty()) {
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear History",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                }
            },
        )

        if (uiState.items.isEmpty()) {
            EmptyState(
                title = "No watch history",
                description = "Videos and media you watch will appear here with your saved playback positions.",
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(
                    start = LumioTheme.spacing.marginMobile,
                    end = LumioTheme.spacing.marginMobile,
                    top = LumioTheme.spacing.space16,
                    bottom = 120.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
            ) {
                items(uiState.items, key = { it.id }) { item ->
                    MediaCard(
                        mediaItem = item,
                        onClick = onMediaClick,
                        position = uiState.positions[item.id],
                        format = CardFormat.LANDSCAPE,
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Watch History") },
            text = { Text("Are you sure you want to clear your entire watch history? This will also reset your saved playback progress.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                ) {
                    Text("Clear", color = LumioTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
