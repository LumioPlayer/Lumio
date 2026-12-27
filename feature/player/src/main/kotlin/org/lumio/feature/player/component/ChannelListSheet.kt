package org.lumio.feature.player.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelListSheet(
    channels: List<MediaItem>,
    currentIndex: Int,
    onChannelSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    isPlaying: Boolean = false,
    playlistTitle: String = "IPTV Channels",
    modifier: Modifier = Modifier,
) {
    val initialScrollIndex = remember(currentIndex, channels.size) {
        (currentIndex - 1).coerceIn(0, (channels.size - 1).coerceAtLeast(0))
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)

    val categories = remember(channels) {
        val unique = channels.mapNotNull { it.artist?.trim()?.ifBlank { null } }.distinct().sorted()
        if (unique.isNotEmpty()) listOf("All") + unique else listOf("All")
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val indexedChannels = remember(channels) {
        channels.mapIndexed { index, item -> Pair(index, item) }
    }

    val filteredChannels = remember(indexedChannels, selectedCategory, searchQuery) {
        indexedChannels.filter { (_, item) ->
            val matchesCategory = if (selectedCategory == "All") {
                true
            } else {
                item.artist?.equals(selectedCategory, ignoreCase = true) == true
            }
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim()
                item.title.contains(q, ignoreCase = true) ||
                    (item.artist?.contains(q, ignoreCase = true) == true)
            }
            matchesCategory && matchesSearch
        }
    }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
    )

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumioTheme.colors.surfaceContainer,
        maxHeight = (screenHeightDp * 0.82f).dp,
        dragHandle = null,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile)
                .padding(top = 8.dp, bottom = 12.dp),
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(LumioTheme.colors.outline.copy(alpha = 0.35f)),
                )
            }

            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = playlistTitle.uppercase(),
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = LumioTheme.colors.onSurface,
                    )
                    Text(
                        text = "•  ${channels.size} channels",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.primary,
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Channels",
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Channel Search Bar
            Surface(
                shape = CircleShape,
                color = LumioTheme.colors.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = LumioTheme.typography.bodyMedium.copy(color = LumioTheme.colors.onSurface),
                        cursorBrush = SolidColor(LumioTheme.colors.primary),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search channels or categories...",
                                    style = LumioTheme.typography.bodyMedium,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(20.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            // Category Filter Chips
            if (categories.size > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                ) {
                    items(categories) { category ->
                        val isSelected = category == selectedCategory
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHigh,
                            border = if (!isSelected) androidx.compose.foundation.BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant) else null,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { selectedCategory = category },
                        ) {
                            Text(
                                text = category,
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Channels List
            if (filteredChannels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No channels match your filter",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f, fill = true),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = filteredChannels,
                        key = { (realIndex, item) -> "${item.id}_$realIndex" },
                    ) { (realIndex, item) ->
                        val isCurrentPlaying = realIndex == currentIndex

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onChannelSelect(realIndex)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrentPlaying) LumioTheme.colors.primary.copy(alpha = 0.14f) else Color.Transparent,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Channel Logo / Placeholder
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LumioTheme.colors.surfaceContainerHigh,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.LiveTv,
                                            contentDescription = null,
                                            tint = if (isCurrentPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        val model = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }
                                        if (model != null) {
                                            AsyncImage(
                                                model = model,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize().padding(4.dp),
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.title,
                                            style = LumioTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (isCurrentPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )

                                        if (isCurrentPlaying) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = LumioTheme.colors.primary,
                                            ) {
                                                Text(
                                                    text = "LIVE",
                                                    style = LumioTheme.typography.labelSmall.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.5.sp,
                                                    ),
                                                    color = LumioTheme.colors.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }

                                    val group = item.artist
                                    if (!group.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = group,
                                            style = LumioTheme.typography.labelSmall,
                                            color = LumioTheme.colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                if (isCurrentPlaying && isPlaying) {
                                    MiniPlayingEqualizer(modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
