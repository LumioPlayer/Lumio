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
import androidx.compose.material.icons.filled.WifiOff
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

@Composable
fun AudioTrackSheet(
    tracks: List<TrackInfo>,
    selectedTrackId: String?,
    audioDelayMs: Long = 0L,
    onAdjustAudioDelay: (Long) -> Unit = {},
    onResetAudioDelay: () -> Unit = {},
    onTrackSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    LumioBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LumioTheme.colors.surfaceContainer.copy(alpha = 0.86f),
        maxHeight = 380.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Audio Tracks",
                subtitle = "${tracks.size} available stream${if (tracks.size != 1) "s" else ""}",
                icon = Icons.Default.Audiotrack,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(tracks, key = { index, track -> "${track.id}_$index" }) { _, track ->
                    val isSelected = track.id == selectedTrackId
                    val subtitle = buildString {
                        track.codec?.let { append(it) }
                        track.channels?.let { append(" • ${it}ch") }
                    }.ifBlank { null }

                    LumioSheetTile(
                        title = track.label ?: track.language ?: "Track ${track.id}",
                        subtitle = subtitle,
                        isSelected = isSelected,
                        leadingIcon = Icons.Default.Audiotrack,
                        onClick = {
                            onTrackSelect(track.id)
                            onDismiss()
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            // Audio Delay / Lip Sync Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Audio Delay (Lip Sync)",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.onSurface,
                    )
                    Text(
                        text = "${if (audioDelayMs > 0) "+" else ""}${audioDelayMs}ms",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (audioDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf(-200L to "-200ms", -50L to "-50ms", 0L to "Reset", 50L to "+50ms", 200L to "+200ms").forEach { (delta, btnText) ->
                        Surface(
                            onClick = {
                                if (delta == 0L) onResetAudioDelay() else onAdjustAudioDelay(delta)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (delta == 0L && audioDelayMs != 0L) LumioTheme.colors.primary.copy(alpha = 0.2f) else LumioTheme.colors.surface,
                            border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                        ) {
                            Text(
                                text = btnText,
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "Adjust if Bluetooth audio lags behind or precedes the video.",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun SubtitleTrackSheet(
    uiState: PlayerUiState,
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
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }
    val style = uiState.subtitleStyle
    val tracks = uiState.tracksState.subtitleTracks
    val selectedTrackId = uiState.tracksState.selectedSubtitleTrackId

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LumioTheme.colors.surfaceContainer.copy(alpha = 0.88f),
        maxHeight = 440.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            // Sheet Header
            LumioSheetHeader(
                title = "Subtitles",
                subtitle = if (selectedTrackId != null) {
                    if (uiState.isExternalSubtitleActive) "External subtitle loaded" else "Embedded stream active"
                } else "Subtitles disabled",
                icon = Icons.Default.Tune,
                trailing = {
                    if (selectedTrackId != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LumioTheme.colors.primary.copy(alpha = 0.15f),
                        ) {
                            Text(
                                text = if (uiState.isExternalSubtitleActive) "EXTERNAL" else "ACTIVE",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                },
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Live Subtitle Preview Box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile)
                    .height(72.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val previewTextColor = style.color.composeColor.copy(alpha = style.opacity.coerceIn(0.1f, 1.0f))
                    val previewBgColor = when (style.background) {
                        SubtitleBackground.NONE -> Color.Transparent
                        SubtitleBackground.SEMI_TRANSPARENT -> Color.Black.copy(alpha = 0.65f)
                        SubtitleBackground.OPAQUE -> Color.Black
                    }
                    val previewShadow = when (style.edgeType) {
                        SubtitleEdgeType.NONE -> null
                        SubtitleEdgeType.OUTLINE -> androidx.compose.ui.graphics.Shadow(color = Color.Black, offset = Offset(0f, 0f), blurRadius = 6f)
                        SubtitleEdgeType.SHADOW -> androidx.compose.ui.graphics.Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(3f, 3f), blurRadius = 4f)
                    }
                    val previewAlign = when (style.horizontalAlignment) {
                        SubtitleHorizontalAlignment.LEFT -> TextAlign.Left
                        SubtitleHorizontalAlignment.CENTER -> TextAlign.Center
                        SubtitleHorizontalAlignment.RIGHT -> TextAlign.Right
                    }

                    Text(
                        text = "The quick brown fox jumps over the lazy dog.",
                        color = previewTextColor,
                        fontSize = (style.effectiveSizeSp.coerceIn(12f, 22f)).sp,
                        textAlign = previewAlign,
                        style = androidx.compose.ui.text.TextStyle(
                            shadow = previewShadow,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier
                            .background(previewBgColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile),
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
                    listOf("Tracks", "Style", "Sync & Position").forEachIndexed { index, title ->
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
                            .height(340.dp)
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
                                onDismiss()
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
                                    onDismiss()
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
                    }
                }

                1 -> {
                    // STYLE TAB
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                    ) {
                        // Live Subtitle Preview Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF020617))
                                    )
                                )
                                .padding(12.dp),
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

                        // Size Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Size",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Text(
                                    text = "${style.fontSizeSp} sp",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.primary,
                                )
                            }
                            LumioThinSlider(
                                value = style.fontSizeSp.toFloat(),
                                onValueChange = { onSetFontSize(it.toInt()) },
                                valueRange = 12f..32f,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        // Scale Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Scale",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Text(
                                    text = "${(style.scale * 100).toInt()}%",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.primary,
                                )
                            }
                            LumioThinSlider(
                                value = style.scale,
                                onValueChange = onSetScale,
                                valueRange = 0.8f..1.6f,
                                modifier = Modifier.fillMaxWidth(),
                            )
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

                2 -> {
                    // SYNC & POSITION TAB
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                    ) {
                        // Subtitle Delay Offset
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
                                    Text(
                                        text = "${if (delaySec > 0) "+" else ""}${String.format(java.util.Locale.US, "%.1f", delaySec)}s (${uiState.subtitleDelayMs}ms)",
                                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (uiState.subtitleDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                    )
                                }

                                LumioThinSlider(
                                    value = uiState.subtitleDelayMs.toFloat(),
                                    onValueChange = { onSetSubtitleDelay(it.toLong()) },
                                    valueRange = -5000f..5000f,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    listOf(-500L to "-0.5s", -100L to "-0.1s", 0L to "Reset", 100L to "+0.1s", 500L to "+0.5s").forEach { (delta, btnText) ->
                                        Surface(
                                            onClick = {
                                                if (delta == 0L) onResetDelay() else onAdjustDelay(delta)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (delta == 0L && uiState.subtitleDelayMs != 0L) LumioTheme.colors.primary.copy(alpha = 0.2f) else LumioTheme.colors.surface,
                                            border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                                        ) {
                                            Text(
                                                text = btnText,
                                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = LumioTheme.colors.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            )
                                        }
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

                        // Vertical Offset Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Vertical Offset",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Text(
                                    text = "${style.verticalOffsetPercent}%",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.primary,
                                )
                            }
                            LumioThinSlider(
                                value = style.verticalOffsetPercent.toFloat(),
                                onValueChange = { onSetVerticalOffset(it.toInt()) },
                                valueRange = 0f..100f,
                                modifier = Modifier.fillMaxWidth(),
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
fun SpeedSheet(
    currentSpeed: Float,
    onSpeedSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val presets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    var sliderSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed) }

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LumioTheme.colors.surfaceContainer.copy(alpha = 0.86f),
        maxHeight = 300.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8)
                .padding(bottom = LumioTheme.spacing.space16),
        ) {
            LumioSheetHeader(
                title = "Playback Speed",
                subtitle = "Adjust audio & video playback rate",
                icon = Icons.Default.PlayArrow,
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LumioTheme.colors.primaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "%.2fx".format(currentSpeed),
                            style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                },
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            // Quick Preset Chips (Compact horizontal flow)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { speed ->
                    val isSelected = kotlin.math.abs(speed - currentSpeed) < 0.04f
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSpeedSelect(speed)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                        border = if (isSelected) null else BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${speed}x",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space24))

            // Fine-grained continuous Slider
            Column(modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Fine Control",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    Text(
                        text = "%.2fx".format(sliderSpeed),
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.primary,
                    )
                }

                Slider(
                    value = sliderSpeed,
                    onValueChange = {
                        sliderSpeed = it
                        onSpeedSelect((it * 20).toInt() / 20f)
                    },
                    valueRange = 0.25f..3.0f,
                    steps = 54,
                    colors = SliderDefaults.colors(
                        thumbColor = LumioTheme.colors.primary,
                        activeTrackColor = LumioTheme.colors.primary,
                        inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = "0.25x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                    Text(text = "1.0x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                    Text(text = "2.0x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                    Text(text = "3.0x", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
fun AspectRatioSheet(
    currentMode: VideoResizeMode,
    onModeSelect: (VideoResizeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val modes = listOf(
        VideoResizeMode.FIT to "Fit",
        VideoResizeMode.CROP to "Zoom",
        VideoResizeMode.FILL to "Stretch",
        VideoResizeMode.RATIO_16_9 to "16:9",
        VideoResizeMode.RATIO_4_3 to "4:3",
        VideoResizeMode.ORIGINAL to "Original",
    )

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LumioTheme.colors.surfaceContainer.copy(alpha = 0.86f),
        maxHeight = 230.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8)
                .padding(bottom = LumioTheme.spacing.space12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Aspect Ratio",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = when (currentMode) {
                        VideoResizeMode.FIT -> "Fit to Screen"
                        VideoResizeMode.CROP -> "Zoom to Fill"
                        VideoResizeMode.FILL -> "Stretched"
                        VideoResizeMode.RATIO_16_9 -> "16:9 Wide"
                        VideoResizeMode.RATIO_4_3 -> "4:3 Standard"
                        VideoResizeMode.ORIGINAL -> "Original Stream"
                    },
                    style = LumioTheme.typography.labelMedium,
                    color = LumioTheme.colors.primary,
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            modes.chunked(3).forEachIndexed { rowIndex, rowModes ->
                if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowModes.forEach { (mode, title) ->
                        val isSelected = mode == currentMode
                        Surface(
                            onClick = {
                                onModeSelect(mode)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                            border = if (isSelected) null else BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = title,
                                    style = LumioTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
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
fun SleepTimerBottomSheet(
    remainingMinutes: Int?,
    defaultMinutes: Int = 30,
    onSetTimer: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var customMinutes by remember { mutableFloatStateOf(defaultMinutes.toFloat().coerceIn(1f, 120f)) }
    var showCustomPicker by remember { mutableStateOf(false) }

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Sleep Timer",
                subtitle = if (remainingMinutes != null) {
                    if (remainingMinutes == -1) "Active: stops at end of video" else "Active: $remainingMinutes min remaining"
                } else "Turn off playback automatically",
                icon = Icons.Default.Timer,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Turn Off Timer if active
            if (remainingMinutes != null) {
                LumioSheetTile(
                    title = "Turn Off Timer",
                    subtitle = "Cancel active sleep countdown",
                    leadingIcon = Icons.Default.Timer,
                    contentColor = LumioTheme.colors.error,
                    onClick = {
                        onSetTimer(null)
                        onDismiss()
                    },
                )
            }

            // Presets: 15 min, 30 min, 45 min, 60 min
            val presets = listOf(15, 30, 45, 60)
            presets.forEach { minutes ->
                val isSelected = remainingMinutes == minutes
                val isDefault = minutes == defaultMinutes
                LumioSheetTile(
                    title = "$minutes minutes",
                    subtitle = if (isDefault) "Default preference" else null,
                    isSelected = isSelected,
                    leadingIcon = Icons.Default.Timer,
                    onClick = {
                        onSetTimer(minutes)
                        onDismiss()
                    },
                )
            }

            // End of Current Video (-1)
            val isEndOfVideo = remainingMinutes == -1
            LumioSheetTile(
                title = "End of Current Video",
                subtitle = "Pause playback when current media finishes",
                isSelected = isEndOfVideo,
                leadingIcon = Icons.Default.PlayArrow,
                onClick = {
                    onSetTimer(-1)
                    onDismiss()
                },
            )

            // Custom Duration Picker Tile
            LumioSheetTile(
                title = "Custom Duration",
                subtitle = "${customMinutes.toInt()} minutes",
                leadingIcon = Icons.Default.Tune,
                onClick = { showCustomPicker = !showCustomPicker },
            )

            if (showCustomPicker) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
                ) {
                    Slider(
                        value = customMinutes,
                        onValueChange = { customMinutes = it },
                        valueRange = 1f..120f,
                        steps = 118,
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = {
                                onSetTimer(customMinutes.toInt())
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LumioTheme.colors.primary,
                                contentColor = LumioTheme.colors.background,
                            ),
                        ) {
                            Text("Set (${customMinutes.toInt()}m)")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}

@Composable
fun MediaInfoSheet(
    uiState: PlayerUiState,
    onDismiss: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
) {
    val item = uiState.mediaItem ?: return
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    val isAudio = item.isAudio
    val vTrack = uiState.tracksState.videoTracks.firstOrNull()
    val aTrack = uiState.tracksState.audioTracks.firstOrNull()
    val qualityInfo = remember(item, aTrack) {
        org.lumio.core.model.playback.AudioQualityResolver.resolve(item, aTrack)
    }

    val container = item.container ?: item.mimeType ?: if (isAudio) "Audio Stream" else "Media Container"
    val videoCodec = if (isAudio) "None (Audio File)" else (item.videoCodec ?: vTrack?.codec?.substringAfterLast('/') ?: "Auto")
    val videoProfile = if (isAudio) "N/A" else if (videoCodec.contains("HEVC", ignoreCase = true)) "Main 10" else "Standard"
    val resolution = if (isAudio) "N/A" else (item.formattedResolution ?: if (item.width != null && item.height != null) "${item.width} × ${item.height}" else if (vTrack?.width != null && vTrack.height != null) "${vTrack.width} × ${vTrack.height}" else "Default")
    val frameRate = if (isAudio) "N/A" else (item.frameRate?.let { "%.2f FPS".format(it) } ?: vTrack?.frameRate?.let { "%.2f FPS".format(it) } ?: "Variable")
    val videoBitrate = if (isAudio) "N/A" else (item.bitrate?.let { "%.1f Mbps".format(it / 1_000_000.0) } ?: vTrack?.bitrate?.let { "%.1f Mbps".format(it / 1_000_000.0) } ?: "Dynamic")
    val colorSpace = if (isAudio) "N/A" else if (item.isHdr) "BT.2020 (10-bit)" else "BT.709 (8-bit)"
    val hdrFormat = if (isAudio) "N/A" else (item.hdrFormat ?: if (item.isHdr) "HDR10" else "SDR")

    val audioCodec = aTrack?.codec?.substringAfterLast('/') ?: item.audioCodec ?: if (isAudio) (item.mimeType ?: "Audio") else "Auto"
    val audioChannels = when (aTrack?.channels) {
        6 -> "5.1 Surround"
        8 -> "7.1 Surround"
        2 -> "2.0 Stereo"
        1 -> "1.0 Mono"
        null -> if (isAudio) "Stereo" else "Auto"
        else -> "${aTrack.channels} Channels"
    }
    val sampleRate = qualityInfo.sampleRateFormatted ?: aTrack?.sampleRate?.let { "${it / 1000} kHz" } ?: "48 kHz"
    val itemBitrate = item.bitrate
    val audioBitrate = qualityInfo.bitrateFormatted ?: aTrack?.bitrate?.let { "${it / 1000} kbps" } ?: if (isAudio && itemBitrate != null) "${itemBitrate / 1000} kbps" else "Dynamic"

    val subtitles = uiState.tracksState.subtitleTracks

    val mediaInfoText = buildString {
        if (!isAudio) {
            appendLine("VIDEO")
            appendLine("  Container      $container")
            appendLine("  Codec          $videoCodec")
            appendLine("  Profile        $videoProfile")
            appendLine("  Resolution     $resolution")
            appendLine("  Frame rate     $frameRate")
            appendLine("  Bitrate        $videoBitrate")
            appendLine("  Color Space    $colorSpace")
            appendLine("  HDR Format     $hdrFormat")
            appendLine()
        }
        appendLine("AUDIO & DECODING")
        appendLine("  Quality Tier   ${qualityInfo.badgeText}")
        appendLine("  Format         ${qualityInfo.formatFormatted}")
        if (qualityInfo.bitDepthFormatted != null) {
            appendLine("  Bit Depth      ${qualityInfo.bitDepthFormatted}")
        }
        appendLine("  Sample rate    $sampleRate")
        appendLine("  Channels       ${qualityInfo.channelLayoutFormatted ?: audioChannels}")
        appendLine("  Bitrate        $audioBitrate")
        appendLine("  Decoder Engine ${if (qualityInfo.isHiRes || qualityInfo.isLossless) "Android Media3 + Native FFmpeg" else "Android Media3 Platform"}")
        appendLine()
        appendLine("SUBTITLES")
        if (subtitles.isEmpty()) {
            appendLine("  None")
        } else {
            subtitles.forEach { sub ->
                appendLine("  %-14s %s".format(sub.label ?: sub.language ?: "Track ${sub.id}", sub.codec ?: "SRT"))
            }
        }
    }

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Media Information",
                subtitle = item.title,
                icon = Icons.Default.Info,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = LumioTheme.spacing.marginMobile),
            ) {
                item {
                    if (isAudio) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AudioQualityBadge(
                                qualityInfo = qualityInfo,
                                onClick = null,
                            )
                        }
                    }

                    if (!isAudio) {
                        // Video Section
                        SectionHeader(title = "VIDEO")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfoCardTile("Container", container, Modifier.weight(1f))
                            InfoCardTile("Codec", videoCodec, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfoCardTile("Resolution", resolution, Modifier.weight(1f))
                            InfoCardTile("Frame rate", frameRate, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfoCardTile("Bitrate", videoBitrate, Modifier.weight(1f))
                            InfoCardTile("Profile", videoProfile, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfoCardTile("Color Space", colorSpace, Modifier.weight(1f))
                            InfoCardTile("HDR Format", hdrFormat, Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
                    }

                    // Audio Section
                    SectionHeader(title = "AUDIO & DECODING")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoCardTile("Quality Tier", qualityInfo.badgeText, Modifier.weight(1f))
                        InfoCardTile("Format", qualityInfo.formatFormatted, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoCardTile("Sample rate", sampleRate, Modifier.weight(1f))
                        InfoCardTile("Bit Depth", qualityInfo.bitDepthFormatted ?: "16-bit", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoCardTile("Channels", qualityInfo.channelLayoutFormatted ?: audioChannels, Modifier.weight(1f))
                        InfoCardTile("Bitrate", audioBitrate, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoCardTile(
                        label = "Decoder Engine",
                        value = if (qualityInfo.isHiRes || qualityInfo.isLossless) "Android Media3 + Native FFmpeg" else "Android Media3 Platform",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                    // Subtitles Section
                    SectionHeader(title = "SUBTITLES")
                    if (subtitles.isEmpty()) {
                        InfoCardTile("Embedded", "None", Modifier.fillMaxWidth())
                    } else {
                        subtitles.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                InfoCardTile(
                                    label = pair[0].label ?: pair[0].language ?: "Track ${pair[0].id}",
                                    value = pair[0].codec ?: "SRT",
                                    modifier = Modifier.weight(1f),
                                )
                                if (pair.size > 1) {
                                    InfoCardTile(
                                        label = pair[1].label ?: pair[1].language ?: "Track ${pair[1].id}",
                                        value = pair[1].codec ?: "SRT",
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
            ) {
                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(mediaInfoText))
                        copied = true
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                        contentColor = LumioTheme.colors.primary,
                    ),
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(LumioTheme.spacing.space8))
                    Text(text = if (copied) "Copied!" else "Copy Info")
                }

                if (onDeleteClick != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onDeleteClick()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = LumioTheme.colors.error,
                        ),
                        border = BorderStroke(1.dp, LumioTheme.colors.error.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = LumioTheme.colors.error,
                        )
                        Spacer(modifier = Modifier.width(LumioTheme.spacing.space8))
                        Text(text = "Delete File", color = LumioTheme.colors.error)
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = LumioTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        ),
        color = LumioTheme.colors.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun MonoInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = LumioTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            color = LumioTheme.colors.onSurfaceVariant,
        )
        Text(
            text = value,
            style = LumioTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
            ),
            color = LumioTheme.colors.onSurface,
        )
    }
}

@Composable
private fun InfoCardTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.7f),
        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    fontSize = 10.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = LumioTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                ),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun MiniPlayingEqualizer(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "miniEq")
    val b1 by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 by infiniteTransition.animateFloat(
        initialValue = 14f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 by infiniteTransition.animateFloat(
        initialValue = 6f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(tween(320, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    Row(
        modifier = modifier.size(width = 16.dp, height = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(modifier = Modifier.width(3.dp).height(b1.dp).clip(RoundedCornerShape(1.dp)).background(LumioTheme.colors.primary))
        Box(modifier = Modifier.width(3.dp).height(b2.dp).clip(RoundedCornerShape(1.dp)).background(LumioTheme.colors.primary))
        Box(modifier = Modifier.width(3.dp).height(b3.dp).clip(RoundedCornerShape(1.dp)).background(LumioTheme.colors.primary))
    }
}

@Composable
fun QueueSheet(
    queue: List<MediaItem>,
    currentIndex: Int,
    onTrackSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    currentMediaItem: MediaItem? = null,
    isPlaying: Boolean = false,
    currentPosition: Duration = Duration.ZERO,
    duration: Duration = Duration.ZERO,
    onTogglePlayPause: () -> Unit = {},
    onPlayNext: () -> Unit = {},
    onPlayPrevious: () -> Unit = {},
    onSeekTo: (Duration) -> Unit = {},
    onMoveQueueItem: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onRemoveQueueItem: ((index: Int) -> Unit)? = null,
) {
    val initialScrollIndex = remember(currentIndex, queue.size) {
        (currentIndex - 1).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)

    val activeItem = currentMediaItem ?: queue.getOrNull(currentIndex)
    val activeArtUri = activeItem?.let { it.uri.ifBlank { it.path } }
    val activePalette = rememberArtworkPalette(activeArtUri)

    // Intercept overscroll so swiping up / scrolling within the list doesn't dismiss the sheet
    val nestedScrollConnection = remember(listState) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): Offset {
                return Offset(0f, available.y)
            }
        }
    }

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LumioTheme.colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8)
                .padding(bottom = LumioTheme.spacing.space12),
        ) {
            // Top Pinned Featured "Now Playing" Card with Artwork Gradient
            if (activeItem != null) {
                val nowPlayingGradient = Brush.horizontalGradient(
                    colors = listOf(
                        activePalette.dominantColor.copy(alpha = 0.40f),
                        activePalette.secondaryColor.copy(alpha = 0.25f),
                        LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.80f),
                    )
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, activePalette.dominantColor.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .background(nowPlayingGradient)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        // Header inside Now Playing card: NOW PLAYING indicator + Close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "NOW PLAYING",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = LumioTheme.colors.primary,
                                )
                                if (isPlaying) {
                                    MiniPlayingEqualizer(modifier = Modifier.padding(start = 6.dp))
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LumioTheme.colors.surfaceContainerLow,
                                modifier = Modifier.size(48.dp),
                            ) {
                                val model = activeItem.uri.ifBlank { activeItem.path }.takeIf { it.isNotBlank() }
                                if (model != null) {
                                    AsyncImage(
                                        model = model,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeItem.title,
                                    style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeItem.artist ?: activeItem.album ?: "Lumio Music",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = onPlayPrevious,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = LumioTheme.colors.onSurface,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }

                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = LumioTheme.colors.primary,
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = LumioTheme.colors.onPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = onPlayNext,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Next",
                                        tint = LumioTheme.colors.onSurface,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }

                        // Interactive Scrubber Bar
                        if (duration > Duration.ZERO) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val durationMs = duration.inWholeMilliseconds.toFloat()
                            val currentPosMs = currentPosition.inWholeMilliseconds.toFloat()

                            var isScrubbing by remember { mutableStateOf(false) }
                            var scrubPosMs by remember { mutableFloatStateOf(currentPosMs) }

                            val displayPosMs = if (isScrubbing) scrubPosMs else currentPosMs

                            LumioThinSlider(
                                value = displayPosMs.coerceIn(0f, durationMs),
                                onValueChange = { pos ->
                                    isScrubbing = true
                                    scrubPosMs = pos
                                },
                                onValueChangeFinished = {
                                    onSeekTo(scrubPosMs.toLong().milliseconds)
                                    isScrubbing = false
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp),
                                activeTrackColor = LumioTheme.colors.primary,
                                inactiveTrackColor = LumioTheme.colors.surfaceContainerLowest.copy(alpha = 0.5f),
                                thumbColor = LumioTheme.colors.primary,
                                trackHeight = 3.dp,
                                thumbNormalRadius = 5.dp,
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = TimeFormatter.formatDuration(displayPosMs.toLong()),
                                    style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                                val remainingMs = (durationMs - displayPosMs).toLong().coerceAtLeast(0L)
                                Text(
                                    text = "-${TimeFormatter.formatDuration(remainingMs)}",
                                    style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Up Next Sub-header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "UP NEXT",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                )
                Text(
                    text = "${queue.size} track${if (queue.size != 1) "s" else ""}",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.primary,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Queue is empty",
                        style = LumioTheme.typography.bodyLarge,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(queue, key = { index, item -> "${item.id}_$index" }) { realIndex, item ->
                        val isCurrentPlaying = realIndex == currentIndex
                        val isPlayed = realIndex < currentIndex
                        val rowAlpha = if (isPlayed && !isCurrentPlaying) 0.60f else 1.0f

                        val activeGradient = Brush.horizontalGradient(
                            colors = listOf(
                                activePalette.dominantColor.copy(alpha = 0.35f),
                                activePalette.secondaryColor.copy(alpha = 0.20f),
                                LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.60f),
                            ),
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onTrackSelect(realIndex)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrentPlaying) Color.Transparent else Color.Transparent,
                            border = if (isCurrentPlaying) {
                                BorderStroke(1.dp, activePalette.dominantColor.copy(alpha = 0.7f))
                            } else null,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isCurrentPlaying) Modifier.background(activeGradient)
                                        else Modifier
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LumioTheme.colors.surfaceContainerHighest,
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        val model = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }
                                        if (model != null) {
                                            AsyncImage(
                                                model = model,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (item.isAudio) Icons.Default.MusicNote else Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = LumioTheme.colors.primary.copy(alpha = 0.8f),
                                                modifier = Modifier.size(20.dp),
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
                                            color = if (isCurrentPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurface.copy(alpha = rowAlpha),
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
                                                    text = "PLAYING",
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

                                    val sub = item.artist ?: item.album
                                    if (!sub.isNullOrBlank()) {
                                        Text(
                                            text = sub,
                                            style = LumioTheme.typography.labelSmall,
                                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = rowAlpha),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                if (isCurrentPlaying) {
                                    MiniPlayingEqualizer(modifier = Modifier.padding(start = 8.dp))
                                } else if (item.durationMs > 0L) {
                                    Text(
                                        text = TimeFormatter.formatDuration(item.durationMs),
                                        style = LumioTheme.typography.labelSmall,
                                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = rowAlpha * 0.7f),
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }

                                if (onMoveQueueItem != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 4.dp),
                                    ) {
                                        if (realIndex > 0) {
                                            IconButton(
                                                onClick = { onMoveQueueItem(realIndex, realIndex - 1) },
                                                modifier = Modifier.size(28.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowUp,
                                                    contentDescription = "Move Up",
                                                    tint = LumioTheme.colors.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (realIndex < queue.lastIndex) {
                                            IconButton(
                                                onClick = { onMoveQueueItem(realIndex, realIndex + 1) },
                                                modifier = Modifier.size(28.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Move Down",
                                                    tint = LumioTheme.colors.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (onRemoveQueueItem != null && queue.size > 1) {
                                            IconButton(
                                                onClick = { onRemoveQueueItem(realIndex) },
                                                modifier = Modifier.size(28.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove from Queue",
                                                    tint = LumioTheme.colors.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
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

@Composable
fun EqualizerSheet(
    equalizerState: org.lumio.core.platform.audio.EqualizerState,
    onToggleEnabled: (Boolean) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onLoudnessGainChange: (Int) -> Unit = {},
    onBassBoostChange: (Int) -> Unit = {},
    onVirtualizerChange: (Int) -> Unit = {},
    onToggleDialogueClarity: (Boolean) -> Unit = {},
    onToggleVolumeLeveling: (Boolean) -> Unit = {},
) {
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            // Header: Title + Real-time Power Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Audio Equalizer",
                            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = if (equalizerState.isEnabled) "Real-time processing active" else "Processing bypassed",
                            style = LumioTheme.typography.labelSmall,
                            color = if (equalizerState.isEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                Switch(
                    checked = equalizerState.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LumioTheme.colors.onPrimary,
                        checkedTrackColor = LumioTheme.colors.primary,
                        uncheckedThumbColor = LumioTheme.colors.outline,
                        uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            if (!equalizerState.isAvailable) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                ) {
                    Text(
                        text = "Equalizer is active during media playback. Start playing audio to adjust frequency bands.",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                // Audio Boost (Loudness Enhancer up to +20 dB)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHigh)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (equalizerState.loudnessGainMb > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Audio Boost (Loudness)",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                        val gainDb = equalizerState.loudnessGainMb / 100
                        val percent = (equalizerState.loudnessGainMb / 1200f * 100).toInt()
                        Text(
                            text = if (equalizerState.loudnessGainMb == 0) "Off" else "+${gainDb} dB ($percent%)",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (equalizerState.loudnessGainMb > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = equalizerState.loudnessGainMb.toFloat(),
                        onValueChange = { onLoudnessGainChange(it.toInt()) },
                        valueRange = 0f..1200f,
                        enabled = equalizerState.isEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                            inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Bass Boost
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHigh)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (equalizerState.bassBoostStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bass Boost",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                        val percent = equalizerState.bassBoostStrength / 10
                        Text(
                            text = if (equalizerState.bassBoostStrength == 0) "Off" else "$percent%",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (equalizerState.bassBoostStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = equalizerState.bassBoostStrength.toFloat(),
                        onValueChange = { onBassBoostChange(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = equalizerState.isEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                            inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // 3D Audio Virtualizer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHigh)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = null,
                                tint = if (equalizerState.virtualizerStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "3D Surround Virtualizer",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                        val percent = equalizerState.virtualizerStrength / 10
                        Text(
                            text = if (equalizerState.virtualizerStrength == 0) "Off" else "$percent%",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (equalizerState.virtualizerStrength > 0) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = equalizerState.virtualizerStrength.toFloat(),
                        onValueChange = { onVirtualizerChange(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = equalizerState.isEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                            inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Speech & Dialogue Clarity (Night Mode)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Speech Clarity (Night Mode)",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Boosts vocal clarity while softening loud explosions",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        Switch(
                            checked = equalizerState.isDialogueClarityEnabled,
                            onCheckedChange = onToggleDialogueClarity,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LumioTheme.colors.onPrimary,
                                checkedTrackColor = LumioTheme.colors.primary,
                                uncheckedThumbColor = LumioTheme.colors.outline,
                                uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Intelligent Volume Leveling (Night Mode Normalizer)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Intelligent Volume Leveling",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Auto-normalizes track volume to prevent loud audio spikes",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        Switch(
                            checked = equalizerState.isVolumeLevelingEnabled,
                            onCheckedChange = onToggleVolumeLeveling,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LumioTheme.colors.onPrimary,
                                checkedTrackColor = LumioTheme.colors.primary,
                                uncheckedThumbColor = LumioTheme.colors.outline,
                                uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

                // Presets Carousel
                if (equalizerState.presets.isNotEmpty()) {
                    Text(
                        text = "PRESETS",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item {
                            val isCustom = equalizerState.currentPresetIndex == -1
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isCustom) LumioTheme.colors.primaryContainer else LumioTheme.colors.surfaceContainerHigh,
                                border = if (isCustom) BorderStroke(1.dp, LumioTheme.colors.primary) else null,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { /* Already custom */ },
                            ) {
                                Text(
                                    text = "Custom",
                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isCustom) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }

                        itemsIndexed(equalizerState.presets) { index, presetName ->
                            val isSelected = equalizerState.currentPresetIndex == index
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) LumioTheme.colors.primaryContainer else LumioTheme.colors.surfaceContainerHigh,
                                border = if (isSelected) BorderStroke(1.dp, LumioTheme.colors.primary) else null,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectPreset(index) },
                            ) {
                                Text(
                                    text = presetName,
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
                }

                // Frequency Bands Slider List (Mobile friendly, ergonomic, non-conflicting touch targets)
                Text(
                    text = "FREQUENCY BANDS",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(equalizerState.bands, key = { it.index }) { band ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = band.formattedFreq,
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                                modifier = Modifier.width(64.dp),
                            )

                            LumioThinSlider(
                                value = band.levelMb.toFloat(),
                                onValueChange = { newVal ->
                                    onBandLevelChange(band.index, newVal.toInt())
                                },
                                valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                                enabled = equalizerState.isEnabled,
                                modifier = Modifier.weight(1f),
                            )

                            Text(
                                text = band.formattedGain,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                ),
                                color = if (band.levelMb != 0 && equalizerState.isEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.width(52.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Reset Action
                Button(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                        contentColor = LumioTheme.colors.primary,
                    ),
                ) {
                    Text(text = "Reset to Flat (0 dB)")
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}

@Composable
fun LyricsSheet(
    uiState: PlayerUiState,
    onSeekTo: (Duration) -> Unit,
    onRetry: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val lyrics = uiState.lyrics
    val lines = lyrics?.lines ?: emptyList()
    val isSynced = lyrics?.isSynchronized == true && lines.isNotEmpty()
    val currentPosMs = uiState.currentPosition.inWholeMilliseconds

    val activeIndex = if (isSynced) {
        lines.indexOfLast { it.timestampMs <= currentPosMs }
    } else -1

    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "Lyrics",
                        style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurface,
                    )
                    uiState.mediaItem?.let { item ->
                        val sub = item.artist ?: item.album
                        if (!sub.isNullOrBlank()) {
                            Text(
                                text = "${item.title} • $sub",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (isSynced) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = LumioTheme.colors.primary.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = "SYNCED",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = LumioTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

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
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        itemsIndexed(lines) { index, line ->
                            val isActive = index == activeIndex
                            val isPast = index < activeIndex
                            val textColor by animateColorAsState(
                                targetValue = if (isActive) LumioTheme.colors.primary else if (isPast) LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f) else LumioTheme.colors.onSurface.copy(alpha = 0.8f),
                                label = "lyricTextColor",
                            )

                            Text(
                                text = line.text.ifBlank { "♪" },
                                style = if (isActive) {
                                    LumioTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        lineHeight = 26.sp,
                                    )
                                } else {
                                    LumioTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp,
                                    )
                                },
                                color = textColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onSeekTo(line.timestampMs.milliseconds)
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }
                !lyrics?.plainText.isNullOrBlank() -> {
                    val lines = lyrics?.plainText?.lines().orEmpty()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(lines) { textLine ->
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
                                shape = RoundedCornerShape(20.dp),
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
                            .height(240.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Audiotrack,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary.copy(alpha = 0.35f),
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No lyrics found",
                                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Place an .lrc file in the song folder or connect to internet",
                                style = LumioTheme.typography.bodySmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}

@Composable
fun DecoderSheet(
    currentPriority: org.lumio.core.model.playback.DecoderPriority,
    onPrioritySelect: (org.lumio.core.model.playback.DecoderPriority) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(
        Triple(
            org.lumio.core.model.playback.DecoderPriority.AUTO,
            "Auto (Recommended)",
            "Hardware decoding with automatic software fallback on errors",
        ),
        Triple(
            org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE,
            "Hardware",
            "Force hardware acceleration; uses device SoC MediaCodec decoders",
        ),
        Triple(
            org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE,
            "Software",
            "Force CPU software decoding; maximum compatibility for challenging streams",
        ),
    )

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Decoder Engine",
                subtitle = "Choose hardware or software video decoding",
                icon = Icons.Default.Settings,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            Column(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space4)) {
                options.forEach { (priority, title, description) ->
                    val isSelected = priority == currentPriority
                    LumioSheetTile(
                        title = title,
                        subtitle = description,
                        isSelected = isSelected,
                        leadingIcon = Icons.Default.Settings,
                        onClick = {
                            onPrioritySelect(priority)
                            onDismiss()
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}

@Composable
fun MoreOptionsSheet(
    uiState: org.lumio.feature.player.PlayerUiState,
    onToggleLock: () -> Unit,
    onSelectDecoder: () -> Unit,
    onSelectSleepTimer: () -> Unit,
    onSelectMediaInfo: () -> Unit,
    onToggleStats: () -> Unit,
    onDeleteClick: () -> Unit,
    onTakeScreenshot: () -> Unit = {},
    onToggleQuickAction: (org.lumio.feature.player.PlayerQuickAction) -> Unit = {},
    onToggleAudioMode: () -> Unit = {},
    onSelectAudioOutput: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCustomizingBar by remember { mutableStateOf(false) }

    LumioBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Playback Options",
                subtitle = "Preferences and tools for active media",
                icon = Icons.Default.Settings,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Audio-Only Mode (Music Mode) Tile
            LumioSheetTile(
                title = if (uiState.forceAudioMode) "Switch to Video Mode" else "Play as Audio (Music Mode)",
                subtitle = if (uiState.forceAudioMode) "Resume video rendering surface" else "Listen with screen off or multitask in background",
                leadingIcon = Icons.Default.Headphones,
                onClick = {
                    onDismiss()
                    onToggleAudioMode()
                },
            )

            // Audio Output Device Destination Tile
            val activeDevice = uiState.audioOutputDevices.firstOrNull { it.isSelected }
            val outputSubtitle = activeDevice?.let { "${it.name} (${it.type.name.lowercase().replace('_', ' ')})" }
                ?: "Switch between phone speaker, Bluetooth, or headphones"
            LumioSheetTile(
                title = "Audio Output Device",
                subtitle = outputSubtitle,
                leadingIcon = Icons.AutoMirrored.Filled.VolumeUp,
                onClick = {
                    onDismiss()
                    onSelectAudioOutput()
                },
            )

            // Quick Actions Customization Tile
            LumioSheetTile(
                title = "Customize Quick-Action Bar",
                subtitle = "${uiState.quickActions.size} favorite tools on player bar",
                leadingIcon = Icons.Default.Tune,
                onClick = { isCustomizingBar = !isCustomizingBar },
            )

            if (isCustomizingBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Select tools to show directly on the player bar (up to 5):",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    org.lumio.feature.player.PlayerQuickAction.entries.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowItems.forEach { action ->
                                val isSelected = uiState.quickActions.contains(action)
                                Surface(
                                    onClick = { onToggleQuickAction(action) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surface,
                                    border = BorderStroke(1.dp, if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = action.label,
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 0. Capture Frame
            LumioSheetTile(
                title = "Capture Frame",
                subtitle = "Save pristine uncompressed frame to Pictures/Lumio",
                leadingIcon = Icons.Default.CameraAlt,
                onClick = {
                    onDismiss()
                    onTakeScreenshot()
                },
            )

            // 1. Lock Screen Action
            LumioSheetTile(
                title = "Lock Screen",
                subtitle = "Disable gestures and controls during playback",
                leadingIcon = Icons.Default.Lock,
                onClick = {
                    onDismiss()
                    onToggleLock()
                },
            )

            // 2. Decoder
            val decoderSubtitle = when (uiState.decoderPriority) {
                org.lumio.core.model.playback.DecoderPriority.AUTO -> "Auto (Hardware with SW fallback)"
                org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE -> "Force Hardware (MediaCodec)"
                org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> "Force Software (FFmpeg)"
            }
            LumioSheetTile(
                title = "Decoder Engine",
                subtitle = decoderSubtitle,
                leadingIcon = Icons.Default.Settings,
                onClick = {
                    onDismiss()
                    onSelectDecoder()
                },
            )

            // 3. Sleep Timer
            val timerSubtitle = if (uiState.sleepTimerRemainingMinutes != null) {
                "${uiState.sleepTimerRemainingMinutes} minutes remaining"
            } else {
                "Turn off playback automatically"
            }
            LumioSheetTile(
                title = "Sleep Timer",
                subtitle = timerSubtitle,
                leadingIcon = Icons.Default.Timer,
                onClick = {
                    onDismiss()
                    onSelectSleepTimer()
                },
            )

            // 4. Media Info
            LumioSheetTile(
                title = "Media Information",
                subtitle = "Resolution, codecs, and stream properties",
                leadingIcon = Icons.Default.Info,
                onClick = {
                    onDismiss()
                    onSelectMediaInfo()
                },
            )

            // 5. Stats for Nerds
            LumioSheetTile(
                title = "Stats for Nerds (HUD)",
                subtitle = if (uiState.debugOverlayEnabled) "Enabled" else "Disabled",
                isSelected = uiState.debugOverlayEnabled,
                leadingIcon = Icons.Default.BugReport,
                onClick = {
                    onDismiss()
                    onToggleStats()
                },
            )

            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
                color = LumioTheme.colors.outlineVariant.copy(alpha = 0.3f),
            )

            // 6. Delete File (Destructive)
            LumioSheetTile(
                title = "Delete File",
                subtitle = "Permanently remove this file from your device",
                leadingIcon = Icons.Default.Delete,
                contentColor = LumioTheme.colors.error,
                onClick = {
                    onDismiss()
                    onDeleteClick()
                },
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}

@Composable
fun AudioOutputSheet(
    devices: List<org.lumio.core.platform.audio.AudioOutputDevice>,
    onSelectDevice: (org.lumio.core.platform.audio.AudioOutputDevice) -> Unit,
    onOpenSoundSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LumioBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Audio Output",
                subtitle = "Choose device for sound playback",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            if (devices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Default audio device active",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            } else {
                devices.forEach { device ->
                    val icon = when (device.type) {
                        org.lumio.core.platform.audio.AudioDeviceType.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
                        org.lumio.core.platform.audio.AudioDeviceType.WIRED_HEADPHONES -> Icons.Default.Headphones
                        org.lumio.core.platform.audio.AudioDeviceType.BLUETOOTH -> Icons.Default.Bluetooth
                        org.lumio.core.platform.audio.AudioDeviceType.USB -> Icons.Default.Usb
                        else -> Icons.Default.Speaker
                    }
                    val typeLabel = when (device.type) {
                        org.lumio.core.platform.audio.AudioDeviceType.SPEAKER -> "Phone Speaker"
                        org.lumio.core.platform.audio.AudioDeviceType.WIRED_HEADPHONES -> "Wired Headphones / Headset"
                        org.lumio.core.platform.audio.AudioDeviceType.BLUETOOTH -> "Bluetooth Audio Device"
                        org.lumio.core.platform.audio.AudioDeviceType.USB -> "USB Audio Output"
                        else -> "Audio Output"
                    }
                    LumioSheetTile(
                        title = device.name,
                        subtitle = typeLabel,
                        leadingIcon = icon,
                        isSelected = device.isSelected,
                        onClick = {
                            onSelectDevice(device)
                        },
                    )
                }
            }

            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(
                    horizontal = LumioTheme.spacing.marginMobile,
                    vertical = LumioTheme.spacing.space8,
                ),
                color = LumioTheme.colors.outlineVariant.copy(alpha = 0.3f),
            )

            LumioSheetTile(
                title = "System Sound Settings",
                subtitle = "Open Android sound & Bluetooth preferences",
                leadingIcon = Icons.Default.Settings,
                onClick = {
                    onDismiss()
                    onOpenSoundSettings()
                },
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}


