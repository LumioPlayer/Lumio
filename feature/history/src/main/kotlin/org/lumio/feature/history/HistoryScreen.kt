package org.lumio.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import org.lumio.media.playback.api.PlaybackEngine
import javax.inject.Inject
import kotlin.time.Duration

data class HistoryUiState(
    val items: List<MediaItem> = emptyList(),
    val positions: Map<String, PlaybackPosition> = emptyMap(),
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val playbackEngine: PlaybackEngine,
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

    fun playQueue(items: List<MediaItem>, startIndex: Int = 0, shuffle: Boolean = false, onReady: () -> Unit = {}) {
        if (items.isEmpty()) return
        val listToPlay = if (shuffle) items.shuffled() else items
        val targetIndex = if (shuffle) 0 else startIndex.coerceIn(0, listToPlay.lastIndex)
        val targetItem = listToPlay[targetIndex]
        viewModelScope.launch {
            val sameType = listToPlay.filter { if (targetItem.isAudio) it.isAudio else it.isVideo }
            val effectiveTargetIndex = sameType.indexOfFirst { it.id == targetItem.id }.coerceAtLeast(0)
            if (sameType.isNotEmpty()) {
                playbackEngine.load(sameType[effectiveTargetIndex], sameType, Duration.ZERO)
                playbackEngine.play()
            }
            onReady()
        }
    }

    fun removeHistoryItem(itemId: String) {
        viewModelScope.launch {
            mediaRepository.removeWatchHistoryItem(itemId)
        }
    }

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
        onMediaClick = { clickedItem ->
            val idx = uiState.items.indexOfFirst { it.id == clickedItem.id }.coerceAtLeast(0)
            viewModel.playQueue(uiState.items, idx, false) {
                onMediaClick(clickedItem)
            }
        },
        onPlayQueue = { list, start, shuffle -> viewModel.playQueue(list, start, shuffle) },
        onRemoveHistoryItem = viewModel::removeHistoryItem,
        onClearHistory = viewModel::clearHistory,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onMediaClick: (MediaItem) -> Unit,
    onPlayQueue: (List<MediaItem>, Int, Boolean) -> Unit = { _, _, _ -> },
    onRemoveHistoryItem: (String) -> Unit = {},
    onClearHistory: () -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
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

        val haptic = LocalHapticFeedback.current

        if (uiState.items.isEmpty()) {
            EmptyState(
                title = "No watch history",
                description = "Videos and media you watch will appear here with your saved playback positions.",
                actionLabel = if (onBackClick != null) "Explore Library" else null,
                onActionClick = onBackClick,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val first = uiState.items.firstOrNull() ?: return@Button
                        onPlayQueue(uiState.items, 0, false)
                        onMediaClick(first)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = LumioTheme.customShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Play All",
                        style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val first = uiState.items.shuffled().firstOrNull() ?: return@OutlinedButton
                        onPlayQueue(uiState.items, 0, true)
                        onMediaClick(first)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = LumioTheme.customShapes.pill,
                    border = BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = LumioTheme.colors.onSurface,
                    ),
                ) {
                    Icon(imageVector = Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Shuffle",
                        style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(
                    start = LumioTheme.spacing.marginMobile,
                    end = LumioTheme.spacing.marginMobile,
                    top = LumioTheme.spacing.space8,
                    bottom = 16.dp + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
            ) {
                items(uiState.items, key = { it.id }) { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    ) {
                        MediaCard(
                            mediaItem = item,
                            onClick = onMediaClick,
                            position = uiState.positions[item.id],
                            format = if (item.isAudio) CardFormat.SQUARE else CardFormat.LANDSCAPE,
                        )
                        IconButton(
                            onClick = { onRemoveHistoryItem(item.id) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(28.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove from history",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = LumioTheme.customShapes.cardLarge,
            containerColor = LumioTheme.colors.surfaceContainerHigh,
            title = {
                Text(
                    "Clear Watch History",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                Text(
                    "Are you sure you want to clear your entire watch history? This will also reset your saved playback progress.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                ) {
                    Text("Clear", color = LumioTheme.colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
        )
    }
}
