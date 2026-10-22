package org.lumio.feature.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.data.repository.MediaRepository
import org.lumio.media.playback.api.PlaybackEngine
import javax.inject.Inject
import kotlin.time.Duration

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val playbackEngine: PlaybackEngine,
) : ViewModel() {
    val favorites: StateFlow<List<MediaItem>> = mediaRepository.getFavorites().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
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
}

@Composable
fun FavoritesRoute(
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val items by viewModel.favorites.collectAsStateWithLifecycle()

    FavoritesScreen(
        items = items,
        onMediaClick = { clickedItem ->
            val idx = items.indexOfFirst { it.id == clickedItem.id }.coerceAtLeast(0)
            viewModel.playQueue(items, idx, false) {
                onMediaClick(clickedItem)
            }
        },
        onPlayQueue = { list, start, shuffle -> viewModel.playQueue(list, start, shuffle) },
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun FavoritesScreen(
    items: List<MediaItem>,
    onMediaClick: (MediaItem) -> Unit,
    onPlayQueue: (List<MediaItem>, Int, Boolean) -> Unit = { _, _, _ -> },
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
        LumioTopBar(
            title = "Favorites",
            onBackClick = onBackClick,
        )

        val haptic = LocalHapticFeedback.current

        if (items.isEmpty()) {
            EmptyState(
                title = "No favorites yet",
                description = "Star songs and videos in your library to access them quickly here.",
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
                        val first = items.firstOrNull() ?: return@Button
                        onPlayQueue(items, 0, false)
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
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Play All",
                        style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val first = items.shuffled().firstOrNull() ?: return@OutlinedButton
                        onPlayQueue(items, 0, true)
                        onMediaClick(first)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = LumioTheme.customShapes.pill,
                    border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.5f),
                        contentColor = LumioTheme.colors.onSurface,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = LumioTheme.colors.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Shuffle",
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
                items(items, key = { it.id }) { item ->
                    MediaCard(
                        mediaItem = item,
                        onClick = onMediaClick,
                        format = if (item.isAudio) CardFormat.SQUARE else CardFormat.LANDSCAPE,
                    )
                }
            }
        }
    }
}
