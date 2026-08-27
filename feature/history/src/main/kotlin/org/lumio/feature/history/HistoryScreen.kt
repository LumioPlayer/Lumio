package org.lumio.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.data.repository.MediaRepository
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
) : ViewModel() {
    val historyItems: StateFlow<List<MediaItem>> = mediaRepository.getContinueWatching().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )
}

@Composable
fun HistoryRoute(
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val items by viewModel.historyItems.collectAsStateWithLifecycle()

    HistoryScreen(
        items = items,
        onMediaClick = onMediaClick,
        modifier = modifier,
    )
}

@Composable
fun HistoryScreen(
    items: List<MediaItem>,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(title = "Watch History")

        if (items.isEmpty()) {
            EmptyState(
                title = "No watch history",
                description = "Videos you watch will appear here with your saved playback positions.",
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(LumioTheme.spacing.marginMobile),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
            ) {
                items(items, key = { it.id }) { item ->
                    MediaCard(
                        mediaItem = item,
                        onClick = onMediaClick,
                        format = CardFormat.LANDSCAPE,
                    )
                }
            }
        }
    }
}
