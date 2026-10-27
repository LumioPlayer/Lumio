package org.lumio.feature.player.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
import org.lumio.feature.player.model.SubtitleBackground
import org.lumio.feature.player.model.SubtitleColor
import org.lumio.feature.player.model.SubtitleEdgeType
import org.lumio.feature.player.model.SubtitleHorizontalAlignment
import org.lumio.feature.player.model.SubtitleVerticalPlacement
import org.lumio.feature.player.util.rememberArtworkPalette
import org.lumio.media.playback.api.TracksState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.common.util.TimeFormatter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.TrackInfo
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode


private fun cleanMovieTitle(raw: String): String {
    return raw
        .substringBeforeLast('.')
        .replace(Regex("""(?i)[. _-]+(1080p|720p|2160p|4k|bluray|web-dl|webrip|brrip|x264|x265|hevc|aac|dts|hdrip|repack).*"""), "")
        .replace('.', ' ')
        .replace('_', ' ')
        .trim()
}

@Composable
fun SubtitleTrackSheet(
    uiState: PlayerUiState,
    initialTab: Int = 0,
    audioDelayMs: Long = 0L,
    onAdjustAudioDelay: (Long) -> Unit = {},
    onResetAudioDelay: () -> Unit = {},
    onTrackSelect: (String?) -> Unit,
    onSecondaryTrackSelect: (String?) -> Unit = {},
    onAddSubtitleClick: () -> Unit = {},
    onSetFontSize: (Int) -> Unit = {},
    onSetScale: (Float) -> Unit = {},
    onSetColor: (SubtitleColor) -> Unit = {},
    onSetOpacity: (Float) -> Unit = {},
    onSetBackground: (SubtitleBackground) -> Unit = {},
    onSetEdgeType: (SubtitleEdgeType) -> Unit = {},
    onSetHorizontalAlignment: (SubtitleHorizontalAlignment) -> Unit = {},
    onSetVerticalPlacement: (SubtitleVerticalPlacement) -> Unit = {},
    onSetVerticalOffset: (Int) -> Unit = {},
    onAdjustDelay: (Long) -> Unit = {},
    onSetSubtitleDelay: (Long) -> Unit = {},
    onResetDelay: () -> Unit = {},
    onSetSubtitleSpeed: (Float) -> Unit = {},
    onOpenFloatingSync: ((org.lumio.feature.player.SyncAdjustmentMode) -> Unit)? = null,
    onSearchOnlineSubtitles: (String?, String) -> Unit = { _, _ -> },
    onDownloadOnlineSubtitle: (org.lumio.media.subtitles.RemoteSubtitle) -> Unit = {},
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(initialTab) }
    val style = uiState.subtitleStyle
    val tracks = uiState.tracksState.subtitleTracks
    val selectedTrackId = uiState.tracksState.selectedSubtitleTrackId

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val maxModalHeight = if (isLandscape) (configuration.screenHeightDp * 0.88f).dp.coerceAtMost(320.dp) else 520.dp
    val tabContentHeight = if (isLandscape) (configuration.screenHeightDp * 0.55f).dp.coerceAtMost(200.dp) else 340.dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
        ),
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 320.dp, max = 440.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = maxModalHeight)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF16161A).copy(alpha = 0.98f),
            border = null,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                // Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(LumioTheme.colors.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Subtitle Settings",
                                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = if (selectedTrackId != null) {
                                    if (uiState.isExternalSubtitleActive) "External File Loaded" else "Embedded Stream Active"
                                } else "Subtitles Disabled",
                                style = LumioTheme.typography.labelSmall,
                                color = if (selectedTrackId != null) LumioTheme.colors.primary else Color.White.copy(alpha = 0.55f),
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Tab Selector Pill
                    Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumioTheme.colors.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf("Tracks", "Online", "Style", "Sync / Lip").forEachIndexed { index, title ->
                        val isTabSelected = selectedTab == index
                        Surface(
                            onClick = { selectedTab = index },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isTabSelected) LumioTheme.colors.primary else Color.Transparent,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = title,
                                style = LumioTheme.typography.labelMedium.copy(
                                    fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isTabSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            when (selectedTab) {
                0 -> {
                    // TRACKS TAB
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = tabContentHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
                    ) {
                        Text(
                            text = "PRIMARY SUBTITLE (BOTTOM)",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.primary,
                        )

                        // Off Option
                        val isOff = selectedTrackId == null
                        Surface(
                            onClick = {
                                onTrackSelect(null)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isOff) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                            border = if (isOff) BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Off",
                                    style = LumioTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isOff) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isOff) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                )
                                if (isOff) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        // Subtitle Tracks List
                        tracks.forEach { track ->
                            val isSelected = track.id == selectedTrackId
                            Surface(
                                onClick = {
                                    onTrackSelect(track.id)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)) else null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = track.displayTitle,
                                                style = LumioTheme.typography.bodyLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                ),
                                                color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )

                                            // Badges
                                            if (track.isExternal) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = LumioTheme.colors.primary.copy(alpha = 0.2f),
                                                ) {
                                                    Text(
                                                        text = "EXT",
                                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = LumioTheme.colors.primary,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }

                                            track.formatLabel?.let { fmt ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = LumioTheme.colors.surfaceContainerHighest,
                                                ) {
                                                    Text(
                                                        text = fmt,
                                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = LumioTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }

                                            if (track.isForced) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFFFFB300).copy(alpha = 0.25f),
                                                ) {
                                                    Text(
                                                        text = "FORCED",
                                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color(0xFFFFB300),
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }

                                            if (track.isDefault) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = LumioTheme.colors.surfaceContainerHighest,
                                                ) {
                                                    Text(
                                                        text = "DEFAULT",
                                                        style = LumioTheme.typography.labelSmall,
                                                        color = LumioTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }

                                        if (!track.language.isNullOrBlank() && track.label != null) {
                                            Text(
                                                text = "Language: ${track.language}",
                                                style = LumioTheme.typography.labelSmall,
                                                color = LumioTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                    }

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

                        Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                        // Bilingual / Secondary Subtitle (Top)
                        Text(
                            text = "BILINGUAL SUBTITLE (TOP / SECONDARY)",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.primary,
                        )

                        val secSelectedId = uiState.selectedSecondarySubtitleTrackId
                        val isSecOff = secSelectedId == null
                        Surface(
                            onClick = { onSecondaryTrackSelect(null) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSecOff) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                            border = if (isSecOff) BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Off (Single Subtitle Mode)",
                                    style = LumioTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSecOff) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isSecOff) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                )
                                if (isSecOff) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        tracks.forEach { track ->
                            val isSecSelected = track.id == secSelectedId
                            Surface(
                                onClick = { onSecondaryTrackSelect(track.id) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSecSelected) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                                border = if (isSecSelected) BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)) else null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = track.displayTitle,
                                        style = LumioTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isSecSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = if (isSecSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isSecSelected) {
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

                        Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

                        // + Add Subtitle File Button (SAF)
                        Surface(
                            onClick = onAddSubtitleClick,
                            shape = RoundedCornerShape(14.dp),
                            color = LumioTheme.colors.surfaceContainerHighest,
                            border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Add subtitle file",
                                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.primary,
                                )
                            }
                        }

                        // Search Online Subtitles Button
                        Surface(
                            onClick = {
                                selectedTab = 1
                                onSearchOnlineSubtitles(uiState.mediaItem?.title, "en")
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Search online subtitles (OpenSubtitles)",
                                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = LumioTheme.colors.primary,
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // ONLINE SUBTITLES TAB (OpenSubtitles / VLC style)
                    val cleanedTitle = remember(uiState.mediaItem) {
                        val raw = uiState.mediaItem?.title ?: ""
                        cleanMovieTitle(raw)
                    }
                    var onlineQuery by remember { mutableStateOf(cleanedTitle) }
                    var selectedLang by remember { mutableStateOf("en") }

                    val languages = remember {
                        listOf(
                            "en" to "English",
                            "es" to "Spanish",
                            "fr" to "French",
                            "de" to "German",
                            "hi" to "Hindi",
                            "ar" to "Arabic",
                            "ja" to "Japanese",
                            "zh" to "Chinese",
                            "pt" to "Portuguese",
                            "all" to "All",
                        )
                    }

                    LaunchedEffect(Unit) {
                        if (uiState.onlineSubtitles.isEmpty() && !uiState.isSearchingOnlineSubtitles && uiState.onlineSubtitlesError == null && onlineQuery.isNotBlank()) {
                            onSearchOnlineSubtitles(onlineQuery, selectedLang)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = tabContentHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
                    ) {
                        // Search bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LumioTheme.colors.surfaceContainerHighest,
                                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    androidx.compose.foundation.text.BasicTextField(
                                        value = onlineQuery,
                                        onValueChange = { onlineQuery = it },
                                        textStyle = LumioTheme.typography.bodySmall.copy(color = LumioTheme.colors.onSurface),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Surface(
                                onClick = { onSearchOnlineSubtitles(onlineQuery, if (selectedLang == "all") "" else selectedLang) },
                                shape = RoundedCornerShape(10.dp),
                                color = LumioTheme.colors.primary,
                            ) {
                                Text(
                                    text = "Search",
                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }

                        // Language filter chips
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            items(languages) { (code, name) ->
                                val isSelected = selectedLang == code
                                Surface(
                                    onClick = {
                                        selectedLang = code
                                        onSearchOnlineSubtitles(onlineQuery, if (code == "all") "" else code)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                    border = if (!isSelected) BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.3f)) else null,
                                ) {
                                    Text(
                                        text = name,
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 11.sp,
                                        ),
                                        color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        // Hash / Provider info
                        Text(
                            text = "Powered by OpenSubtitles v2 • Auto 64-bit checksum matching",
                            style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        )

                        // Status / Results
                        when {
                            uiState.isSearchingOnlineSubtitles -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = LumioTheme.colors.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            uiState.onlineSubtitlesError != null -> {
                                Text(
                                    text = uiState.onlineSubtitlesError ?: "",
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.error,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                            uiState.onlineSubtitles.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Search OpenSubtitles for subtitles matching your movie or anime.",
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                            else -> {
                                uiState.onlineSubtitles.forEach { sub ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = LumioTheme.colors.primary.copy(alpha = 0.2f),
                                                    ) {
                                                        Text(
                                                            text = sub.language.uppercase(),
                                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                                            color = LumioTheme.colors.primary,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = LumioTheme.colors.surfaceContainerHighest,
                                                    ) {
                                                        Text(
                                                            text = sub.format.uppercase(),
                                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                                            color = LumioTheme.colors.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                    if (sub.hearingImpaired) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = Color(0xFFFFB300).copy(alpha = 0.2f),
                                                        ) {
                                                            Text(
                                                                text = "HI",
                                                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                                                color = Color(0xFFFFB300),
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = sub.release,
                                                    style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                    color = LumioTheme.colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (sub.downloads > 0) {
                                                    Text(
                                                        text = "${sub.downloads} downloads",
                                                        style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = LumioTheme.colors.onSurfaceVariant,
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Surface(
                                                onClick = { onDownloadOnlineSubtitle(sub) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = LumioTheme.colors.primary,
                                            ) {
                                                Text(
                                                    text = "Apply",
                                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = LumioTheme.colors.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // STYLE TAB
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = tabContentHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
                    ) {
                        // Live Subtitle Preview Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0F172A))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = when (style.horizontalAlignment) {
                                SubtitleHorizontalAlignment.LEFT -> Alignment.CenterStart
                                SubtitleHorizontalAlignment.CENTER -> Alignment.Center
                                SubtitleHorizontalAlignment.RIGHT -> Alignment.CenterEnd
                            },
                        ) {
                            Text(
                                text = "PREVIEW",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.align(Alignment.TopStart),
                            )
                            val previewTextColor = style.color.composeColor.copy(alpha = style.opacity)
                            val shadow = when (style.edgeType) {
                                SubtitleEdgeType.SHADOW -> androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.85f), androidx.compose.ui.geometry.Offset(3f, 3f), 4f)
                                SubtitleEdgeType.OUTLINE -> androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset.Zero, 6f)
                                SubtitleEdgeType.NONE -> null
                            }
                            Text(
                                text = "The quick brown fox jumps over the lazy dog",
                                style = androidx.compose.ui.text.TextStyle(
                                    color = previewTextColor,
                                    fontSize = (style.effectiveSizeSp * 0.8f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = shadow,
                                ),
                                modifier = if (style.background != SubtitleBackground.NONE) {
                                    Modifier
                                        .background(
                                            if (style.background == SubtitleBackground.OPAQUE) Color.Black else Color.Black.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(4.dp),
                                        )
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                } else Modifier,
                            )
                        }

                        // Font Size & Scale (Compact Side-by-Side Steppers)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Font Size
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LumioTheme.colors.surfaceContainerHighest,
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Size: ${style.fontSizeSp}sp",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = LumioTheme.colors.onSurface,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { onSetFontSize((style.fontSizeSp - 2).coerceAtLeast(10)) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Remove,
                                                contentDescription = "Decrease Font Size",
                                                tint = LumioTheme.colors.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onSetFontSize((style.fontSizeSp + 2).coerceAtMost(36)) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Increase Font Size",
                                                tint = LumioTheme.colors.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Scale
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LumioTheme.colors.surfaceContainerHighest,
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Scale: ${(style.scale * 100).toInt()}%",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = LumioTheme.colors.onSurface,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { onSetScale((((style.scale - 0.1f) * 10).roundToInt() / 10f).coerceIn(0.7f, 1.8f)) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Remove,
                                                contentDescription = "Decrease Scale",
                                                tint = LumioTheme.colors.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onSetScale((((style.scale + 0.1f) * 10).roundToInt() / 10f).coerceIn(0.7f, 1.8f)) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Increase Scale",
                                                tint = LumioTheme.colors.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Scale Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(0.8f to "80%", 1.0f to "100%", 1.2f to "120%", 1.5f to "150%").forEach { (scVal, scLabel) ->
                                val isScSelected = kotlin.math.abs(style.scale - scVal) < 0.05f
                                Surface(
                                    onClick = { onSetScale(scVal) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isScSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = scLabel,
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = if (isScSelected) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (isScSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        // Color Selection Chips
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Color",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SubtitleColor.entries.forEach { col ->
                                    val isColSelected = style.color == col
                                    Surface(
                                        onClick = { onSetColor(col) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isColSelected) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                                        border = BorderStroke(
                                            width = if (isColSelected) 2.dp else 1.dp,
                                            color = if (isColSelected) LumioTheme.colors.primary else col.composeColor.copy(alpha = 0.4f),
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .background(col.composeColor, shape = androidx.compose.foundation.shape.CircleShape),
                                            )
                                            Text(
                                                text = col.label,
                                                style = LumioTheme.typography.labelSmall,
                                                color = LumioTheme.colors.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Opacity Chips
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Opacity",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(0.5f to "50%", 0.75f to "75%", 1.0f to "100%").forEach { (opVal, opLabel) ->
                                    val isOpSelected = Math.abs(style.opacity - opVal) < 0.05f
                                    Surface(
                                        onClick = { onSetOpacity(opVal) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isOpSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = opLabel,
                                            style = LumioTheme.typography.labelSmall.copy(
                                                fontWeight = if (isOpSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isOpSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Background
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Background",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SubtitleBackground.entries.forEach { bg ->
                                    val isBgSelected = style.background == bg
                                    Surface(
                                        onClick = { onSetBackground(bg) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isBgSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = bg.label,
                                            style = LumioTheme.typography.labelSmall.copy(
                                                fontWeight = if (isBgSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isBgSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Outline / Shadow
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Edge Style",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SubtitleEdgeType.entries.forEach { edge ->
                                    val isEdgeSelected = style.edgeType == edge
                                    Surface(
                                        onClick = { onSetEdgeType(edge) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isEdgeSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = edge.label,
                                            style = LumioTheme.typography.labelSmall.copy(
                                                fontWeight = if (isEdgeSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isEdgeSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // SYNC & LIP SYNC TAB
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = tabContentHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                    ) {
                        // 1. Lip Sync (Audio Delay)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LumioTheme.colors.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Audiotrack,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Lip Sync (Audio Delay)",
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (onOpenFloatingSync != null) {
                                            Surface(
                                                onClick = { onOpenFloatingSync(org.lumio.feature.player.SyncAdjustmentMode.AUDIO) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = LumioTheme.colors.primary.copy(alpha = 0.18f),
                                            ) {
                                                Text(
                                                    "Float HUD",
                                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = LumioTheme.colors.primary),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${if (audioDelayMs > 0) "+" else ""}${audioDelayMs}ms",
                                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (audioDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        onClick = { onAdjustAudioDelay(-50L) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = LumioTheme.colors.surface,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "-50ms",
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }

                                    Surface(
                                        onClick = onResetAudioDelay,
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (audioDelayMs != 0L) LumioTheme.colors.primary.copy(alpha = 0.2f) else LumioTheme.colors.surface,
                                        modifier = Modifier.weight(1.2f),
                                    ) {
                                        Text(
                                            text = "Reset (0ms)",
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (audioDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }

                                    Surface(
                                        onClick = { onAdjustAudioDelay(50L) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = LumioTheme.colors.surface,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "+50ms",
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = "Synchronize audio dialogue with actor mouth movements.",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // 2. Subtitle Delay Offset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LumioTheme.colors.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val delaySec = uiState.subtitleDelayMs / 1000f
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Subtitle Delay",
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = LumioTheme.colors.onSurface,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (onOpenFloatingSync != null) {
                                            Surface(
                                                onClick = { onOpenFloatingSync(org.lumio.feature.player.SyncAdjustmentMode.SUBTITLE) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = LumioTheme.colors.primary.copy(alpha = 0.18f),
                                            ) {
                                                Text(
                                                    "Float HUD",
                                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = LumioTheme.colors.primary),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${if (delaySec > 0) "+" else ""}${String.format(java.util.Locale.US, "%.1f", delaySec)}s (${uiState.subtitleDelayMs}ms)",
                                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (uiState.subtitleDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                        )
                                    }
                                }



                                // Stepper adjustments (-100ms, Reset, +100ms)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        onClick = { onAdjustDelay(-100L) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = LumioTheme.colors.surface,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "-100ms",
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }

                                    Surface(
                                        onClick = onResetDelay,
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (uiState.subtitleDelayMs != 0L) LumioTheme.colors.primary.copy(alpha = 0.2f) else LumioTheme.colors.surface,
                                        modifier = Modifier.weight(1.2f),
                                    ) {
                                        Text(
                                            text = "Reset (0ms)",
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (uiState.subtitleDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }

                                    Surface(
                                        onClick = { onAdjustDelay(100L) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = LumioTheme.colors.surface,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "+100ms",
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = "+1.0s = subtitles appear later; -1.0s = subtitles appear earlier.",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // Subtitle Speed Scaling
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Subtitle Speed (External Files)",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(0.75f, 0.9f, 1.0f, 1.1f, 1.25f).forEach { spd ->
                                    val isSpdSelected = Math.abs(uiState.subtitleSpeed - spd) < 0.05f
                                    Surface(
                                        onClick = { onSetSubtitleSpeed(spd) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSpdSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "${spd}x",
                                            style = LumioTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSpdSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isSpdSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Horizontal Alignment
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Horizontal Alignment",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SubtitleHorizontalAlignment.entries.forEach { align ->
                                    val isAlignSelected = style.horizontalAlignment == align
                                    Surface(
                                        onClick = { onSetHorizontalAlignment(align) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isAlignSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = align.label,
                                            style = LumioTheme.typography.labelSmall.copy(
                                                fontWeight = if (isAlignSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isAlignSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Vertical Placement
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Vertical Placement",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SubtitleVerticalPlacement.entries.forEach { place ->
                                    val isPlaceSelected = style.verticalPlacement == place
                                    Surface(
                                        onClick = { onSetVerticalPlacement(place) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isPlaceSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = place.label,
                                            style = LumioTheme.typography.labelSmall.copy(
                                                fontWeight = if (isPlaceSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isPlaceSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Vertical Offset Controls (Pills + Stepper)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Vertical Offset",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        onClick = { onSetVerticalOffset((style.verticalOffsetPercent - 5).coerceAtLeast(0)) },
                                        shape = RoundedCornerShape(6.dp),
                                        color = LumioTheme.colors.surfaceContainerHighest,
                                        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = "Lower Offset",
                                            tint = LumioTheme.colors.onSurface,
                                            modifier = Modifier.size(24.dp).padding(4.dp),
                                        )
                                    }
                                    Text(
                                        text = "${style.verticalOffsetPercent}%",
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = LumioTheme.colors.primary,
                                    )
                                    Surface(
                                        onClick = { onSetVerticalOffset((style.verticalOffsetPercent + 5).coerceAtMost(100)) },
                                        shape = RoundedCornerShape(6.dp),
                                        color = LumioTheme.colors.surfaceContainerHighest,
                                        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Raise Offset",
                                            tint = LumioTheme.colors.onSurface,
                                            modifier = Modifier.size(24.dp).padding(4.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(0 to "Bottom", 25 to "Mid-Low", 50 to "Center", 85 to "Top").forEach { (off, label) ->
                                    val isSelected = style.verticalOffsetPercent == off
                                    Surface(
                                        onClick = { onSetVerticalOffset(off) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = label,
                                            style = LumioTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}
}

