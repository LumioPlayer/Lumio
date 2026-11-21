package org.lumio.feature.player.component

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.util.rememberArtworkPalette

@Composable
fun LyricsSheet(
    uiState: PlayerUiState,
    onSeekTo: (Duration) -> Unit,
    onRetry: () -> Unit = {},
    onDismiss: () -> Unit,
    positionStream: StateFlow<Duration>? = null,
    modifier: Modifier = Modifier,
) {
    val lyrics = uiState.lyrics
    val lines = lyrics?.lines ?: emptyList()
    val isSynced = lyrics?.isSynchronized == true && lines.isNotEmpty()

    var syncOffsetMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(uiState.mediaItem?.id) {
        syncOffsetMs = 0L
    }

    // The position stream ticks every ~200ms. Read it lazily inside a derived value so the sheet
    // only re-composes when the *active lyric line* changes, not on every tick (previously the
    // header and the whole lyrics list re-ran on each position update).
    val positionState: State<Duration?> = positionStream?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) }
    val currentLyricIndex = uiState.currentLyricIndex

    val activeIndex by remember(isSynced, lines, currentLyricIndex) {
        derivedStateOf {
            if (!isSynced || lines.isEmpty()) {
                -1
            } else {
                val pos = positionState.value
                if (pos != null) {
                    val adjustedPos = pos.inWholeMilliseconds + syncOffsetMs
                    lines.indexOfLast { it.timestampMs <= adjustedPos }
                } else {
                    currentLyricIndex
                }
            }
        }
    }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val effectiveMaxHeight = (screenHeightDp * 0.90f).dp

    val initialTargetIndex = remember(lines, activeIndex) {
        if (activeIndex >= 0) (activeIndex - 2).coerceAtLeast(0) else 0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialTargetIndex)
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var isManualScrollingPaused by remember { mutableStateOf(false) }
    var isProgrammaticScrolling by remember { mutableStateOf(false) }
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            isManualScrollingPaused = true
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && !isProgrammaticScrolling) {
            isManualScrollingPaused = true
        }
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && !isManualScrollingPaused) {
            isProgrammaticScrolling = true
            try {
                val targetIndex = (activeIndex - 2).coerceAtLeast(0)
                listState.animateScrollToItem(
                    index = targetIndex,
                    scrollOffset = 0,
                )
            } finally {
                isProgrammaticScrolling = false
            }
        }
    }

    var showJumpButton by remember { mutableStateOf(false) }

    LaunchedEffect(listState) {
        snapshotFlow {
            val isScrolling = (listState.isScrollInProgress && !isProgrammaticScrolling) || isUserDragging
            val isOffscreen = activeIndex >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == activeIndex }
            isScrolling to isOffscreen
        }.collectLatest { (isScrolling, isOffscreen) ->
            if (!isOffscreen || !isManualScrollingPaused) {
                showJumpButton = false
            } else if (isScrolling) {
                showJumpButton = true
            } else {
                showJumpButton = true
                delay(4000L)
                showJumpButton = false
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val isScrolling = listState.isScrollInProgress || isUserDragging || isProgrammaticScrolling
            val isInView = activeIndex >= 0 && listState.layoutInfo.visibleItemsInfo.any { it.index == activeIndex }
            isScrolling to isInView
        }.collectLatest { (isScrolling, isInView) ->
            if (isInView && !isScrolling && isManualScrollingPaused) {
                isManualScrollingPaused = false
            }
        }
    }

    val artUri = uiState.mediaItem?.let { it.uri.ifBlank { it.path } } ?: ""
    val palette = rememberArtworkPalette(artUri)
    val dominantColor = palette.dominantColor

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        maxHeight = effectiveMaxHeight,
        containerColor = LumioTheme.colors.surfaceContainerLowest,
        dragHandle = null,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .background(
                    Brush.verticalGradient(
                        0.0f to dominantColor.copy(alpha = 0.25f),
                        0.30f to dominantColor.copy(alpha = 0.08f),
                        0.65f to Color.Transparent,
                        1.0f to Color.Transparent,
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile)
                    .padding(top = 12.dp, bottom = LumioTheme.spacing.space16),
            ) {
                // Header: Title, Artist, Lyrics Format Badge, Copy, Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = LumioTheme.spacing.space8),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = uiState.mediaItem?.title ?: "Lyrics",
                            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val artistOrAlbum = uiState.mediaItem?.let { it.artist ?: it.album }
                        if (!artistOrAlbum.isNullOrBlank()) {
                            Text(
                                text = artistOrAlbum,
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val hasLyrics = isSynced || !lyrics?.plainText.isNullOrBlank()
                        if (hasLyrics) {
                            val clipboardManager = LocalClipboardManager.current
                            val context = LocalContext.current
                            IconButton(
                                onClick = {
                                    val textToCopy = if (isSynced) {
                                        lines.joinToString("\n") { it.text }
                                    } else {
                                        lyrics?.plainText.orEmpty()
                                    }
                                    if (textToCopy.isNotBlank()) {
                                        clipboardManager.setText(AnnotatedString(textToCopy))
                                        Toast.makeText(context, "Lyrics copied to clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy lyrics",
                                    tint = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                if (isSynced) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.70f),
                            border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.30f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        syncOffsetMs -= 500L
                                    },
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                ) {
                                    Text(
                                        text = "-0.5s",
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }

                                val syncLabel = if (syncOffsetMs == 0L) {
                                    "Sync"
                                } else {
                                    val seconds = syncOffsetMs / 1000.0
                                    val sign = if (syncOffsetMs > 0L) "+" else ""
                                    "$sign${String.format(Locale.US, "%.1fs", seconds)}"
                                }
                                Surface(
                                    onClick = {
                                        if (syncOffsetMs != 0L) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            syncOffsetMs = 0L
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (syncOffsetMs != 0L) LumioTheme.colors.primary.copy(alpha = 0.15f) else Color.Transparent,
                                ) {
                                    Text(
                                        text = syncLabel,
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (syncOffsetMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }

                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        syncOffsetMs += 500L
                                    },
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                ) {
                                    Text(
                                        text = "+0.5s",
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

                when {
                    uiState.isLoadingLyrics -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = LumioTheme.colors.primary,
                                    strokeWidth = 2.5.dp,
                                )
                                Text(
                                    text = "Searching lyrics...",
                                    style = LumioTheme.typography.bodyMedium,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    isSynced -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(min = 280.dp, max = 560.dp),
                            contentPadding = PaddingValues(top = 16.dp, bottom = 64.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            itemsIndexed(lines) { index, line ->
                                val isActive = index == activeIndex
                                val isPast = index < activeIndex
                                val textColor by animateColorAsState(
                                    targetValue = when {
                                        isActive -> Color.White
                                        isPast -> LumioTheme.colors.onSurface.copy(alpha = 0.35f)
                                        else -> LumioTheme.colors.onSurface.copy(alpha = 0.65f)
                                    },
                                    animationSpec = tween(250),
                                    label = "lyricTextColor",
                                )
                                val lineBgColor by animateColorAsState(
                                    targetValue = if (isActive) LumioTheme.colors.primary.copy(alpha = 0.12f) else Color.Transparent,
                                    animationSpec = tween(250),
                                    label = "lyricBgColor",
                                )

                                Text(
                                    text = line.text.ifBlank { "♪" },
                                    style = if (isActive) {
                                        LumioTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 24.sp,
                                            lineHeight = 34.sp,
                                        )
                                    } else {
                                        LumioTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 17.sp,
                                            lineHeight = 26.sp,
                                        )
                                    },
                                    color = textColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(lineBgColor)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isManualScrollingPaused = false
                                            showJumpButton = false
                                            val seekTarget = ((line.timestampMs - syncOffsetMs).coerceAtLeast(0L)).milliseconds
                                            onSeekTo(seekTarget)
                                        }
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                )
                            }
                        }
                    }
                    !lyrics?.plainText.isNullOrBlank() -> {
                        val plainLines = lyrics?.plainText?.lines().orEmpty()
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 280.dp, max = 500.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(plainLines) { textLine ->
                                Text(
                                    text = textLine,
                                    style = LumioTheme.typography.bodyLarge,
                                    color = LumioTheme.colors.onSurface,
                                )
                            }
                        }
                    }
                    uiState.isLyricsOffline -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WifiOff,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(48.dp),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No Internet Connection",
                                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Text(
                                    text = "Please connect to the internet to load synchronized lyrics",
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = onRetry,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LumioTheme.colors.surfaceContainerHighest,
                                        contentColor = LumioTheme.colors.primary,
                                    ),
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Retry",
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Audiotrack,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(48.dp),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No lyrics found",
                                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Text(
                                    text = "Place an .lrc file in the song folder or connect to internet",
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = onRetry,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LumioTheme.colors.surfaceContainerHighest,
                                        contentColor = LumioTheme.colors.primary,
                                    ),
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Search again",
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Capsule Pill: Jump to playing line
            androidx.compose.animation.AnimatedVisibility(
                visible = showJumpButton,
                enter = fadeIn(tween(200)) + slideInVertically(tween(250)) { it },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(250)) { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            ) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isManualScrollingPaused = false
                        showJumpButton = false
                        if (activeIndex >= 0) {
                            coroutineScope.launch {
                                isProgrammaticScrolling = true
                                try {
                                    val targetIndex = (activeIndex - 2).coerceAtLeast(0)
                                    listState.animateScrollToItem(
                                        index = targetIndex,
                                        scrollOffset = 0,
                                    )
                                } finally {
                                    isProgrammaticScrolling = false
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    color = LumioTheme.colors.primary,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = LumioTheme.colors.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Jump to current lyric",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onPrimary,
                        )
                    }
                }
            }
        }
    }
}
