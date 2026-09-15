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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiOff
import org.lumio.feature.player.model.SubtitleBackground
import org.lumio.feature.player.model.SubtitleColor
import org.lumio.feature.player.model.SubtitleEdgeType
import org.lumio.feature.player.model.SubtitleHorizontalAlignment
import org.lumio.feature.player.model.SubtitleVerticalPlacement
import org.lumio.media.playback.api.TracksState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import org.lumio.core.designsystem.component.slider.LumioThinSlider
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
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Audio Tracks",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8)) {
                items(tracks, key = { it.id }) { track ->
                    val isSelected = track.id == selectedTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                onTrackSelect(track.id)
                                onDismiss()
                            }
                            .padding(vertical = LumioTheme.spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = track.label ?: track.language ?: "Track ${track.id}",
                                style = LumioTheme.typography.bodyLarge,
                                color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = buildString {
                                    track.codec?.let { append(it) }
                                    track.channels?.let { append(" • ${it}ch") }
                                },
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                            )
                        }
                    }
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
    onResetDelay: () -> Unit = {},
    onSetSubtitleSpeed: (Float) -> Unit = {},
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }
    val style = uiState.subtitleStyle
    val tracks = uiState.tracksState.subtitleTracks
    val selectedTrackId = uiState.tracksState.selectedSubtitleTrackId

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Subtitles",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )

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
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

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
                                        text = "${if (delaySec > 0) "+" else ""}${String.format(java.util.Locale.US, "%.1f", delaySec)}s",
                                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (uiState.subtitleDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                    )
                                }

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

@Composable
fun SubtitleTrackSheet(
    tracks: List<TrackInfo>,
    selectedTrackId: String?,
    onTrackSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    SubtitleTrackSheet(
        uiState = PlayerUiState(tracksState = TracksState(subtitleTracks = tracks, selectedSubtitleTrackId = selectedTrackId)),
        onTrackSelect = onTrackSelect,
        onDismiss = onDismiss,
    )
}

@Composable
fun SpeedSheet(
    currentSpeed: Float,
    onSpeedSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Playback Speed",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space4)) {
                items(speeds) { speed ->
                    val isSelected = speed == currentSpeed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                onSpeedSelect(speed)
                                onDismiss()
                            }
                            .padding(vertical = LumioTheme.spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${speed}x ${if (speed == 1.0f) "(Normal)" else ""}",
                            style = LumioTheme.typography.bodyLarge,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                        )

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                            )
                        }
                    }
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
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Aspect Ratio",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space4)) {
                items(VideoResizeMode.entries.toTypedArray()) { mode ->
                    val isSelected = mode == currentMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                onModeSelect(mode)
                                onDismiss()
                            }
                            .padding(vertical = LumioTheme.spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = mode.label,
                            style = LumioTheme.typography.bodyLarge,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                        )

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                            )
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
    onSetTimer: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var customMinutes by remember { mutableFloatStateOf(20f) }
    var showCustomPicker by remember { mutableStateOf(false) }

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
                Text(
                    text = "Sleep Timer",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )

                if (remainingMinutes != null) {
                    Text(
                        text = if (remainingMinutes == -1) "End of Video" else "${remainingMinutes}m remaining",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            // Turn Off Timer if active
            if (remainingMinutes != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSetTimer(null)
                            onDismiss()
                        }
                        .padding(vertical = LumioTheme.spacing.space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Turn Off Timer",
                        style = LumioTheme.typography.bodyLarge,
                        color = LumioTheme.colors.error,
                    )
                }
            }

            // Presets: 15 min, 30 min, 45 min, 60 min
            val presets = listOf(15, 30, 45, 60)
            presets.forEach { minutes ->
                val isSelected = remainingMinutes == minutes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSetTimer(minutes)
                            onDismiss()
                        }
                        .padding(vertical = LumioTheme.spacing.space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$minutes minutes",
                        style = LumioTheme.typography.bodyLarge,
                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                    )

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                        )
                    }
                }
            }

            // End of Current Video (-1)
            val isEndOfVideo = remainingMinutes == -1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSetTimer(-1)
                        onDismiss()
                    }
                    .padding(vertical = LumioTheme.spacing.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "End of Current Video",
                    style = LumioTheme.typography.bodyLarge,
                    color = if (isEndOfVideo) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                )

                if (isEndOfVideo) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                    )
                }
            }

            // Custom Duration Picker
            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCustomPicker = !showCustomPicker }
                    .padding(vertical = LumioTheme.spacing.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Custom Duration",
                    style = LumioTheme.typography.bodyLarge,
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = "${customMinutes.toInt()} min",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.primary,
                )
            }

            if (showCustomPicker) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.space8, vertical = LumioTheme.spacing.space4),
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
    val sampleRate = aTrack?.sampleRate?.let { "${it / 1000} kHz" } ?: "48 kHz"
    val itemBitrate = item.bitrate
    val audioBitrate = aTrack?.bitrate?.let { "${it / 1000} kbps" } ?: if (isAudio && itemBitrate != null) "${itemBitrate / 1000} kbps" else "Dynamic"

    val subtitles = uiState.tracksState.subtitleTracks

    val mediaInfoText = buildString {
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
        appendLine("AUDIO")
        appendLine("  Codec          $audioCodec")
        appendLine("  Channels       $audioChannels")
        appendLine("  Sample rate    $sampleRate")
        appendLine("  Bitrate        $audioBitrate")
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
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Media Information",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                item {
                    // Video Section
                    SectionHeader(title = "VIDEO")
                    MonoInfoRow(label = "Container", value = container)
                    MonoInfoRow(label = "Codec", value = videoCodec)
                    MonoInfoRow(label = "Profile", value = videoProfile)
                    MonoInfoRow(label = "Resolution", value = resolution)
                    MonoInfoRow(label = "Frame rate", value = frameRate)
                    MonoInfoRow(label = "Bitrate", value = videoBitrate)
                    MonoInfoRow(label = "Color Space", value = colorSpace)
                    MonoInfoRow(label = "HDR Format", value = hdrFormat)

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                    // Audio Section
                    SectionHeader(title = "AUDIO")
                    MonoInfoRow(label = "Codec", value = audioCodec)
                    MonoInfoRow(label = "Channels", value = audioChannels)
                    MonoInfoRow(label = "Sample rate", value = sampleRate)
                    MonoInfoRow(label = "Bitrate", value = audioBitrate)

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                    // Subtitles Section
                    SectionHeader(title = "SUBTITLES")
                    if (subtitles.isEmpty()) {
                        MonoInfoRow(label = "Embedded", value = "None")
                    } else {
                        subtitles.forEach { sub ->
                            MonoInfoRow(
                                label = sub.label ?: sub.language ?: "Track ${sub.id}",
                                value = sub.codec ?: "SRT",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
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
) {
    val initialScrollIndex = remember(currentIndex, queue.size) {
        (currentIndex - 2).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Playing Queue",
                        style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurface,
                    )
                }
                Text(
                    text = "${queue.size} tracks",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.primary,
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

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
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space4),
                ) {
                    itemsIndexed(queue, key = { index, item -> "${item.id}_$index" }) { index, item ->
                        val isPlaying = index == currentIndex
                        val isPlayed = index < currentIndex
                        val rowAlpha = if (isPlayed) 0.55f else 1.0f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isPlaying) LumioTheme.colors.primaryContainer.copy(alpha = 0.35f)
                                    else Color.Transparent,
                                )
                                .then(
                                    if (isPlaying) Modifier.background(
                                        color = Color.Transparent,
                                    ) else Modifier
                                )
                                .clickable {
                                    onTrackSelect(index)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                            tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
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
                                        style = LumioTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (isPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurface.copy(alpha = rowAlpha),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isPlaying) {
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
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }

                                val sub = item.artist ?: item.album
                                if (!sub.isNullOrBlank()) {
                                    Text(
                                        text = sub,
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = rowAlpha),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (isPlaying) {
                                MiniPlayingEqualizer(modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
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
                        checkedThumbColor = Color.White,
                        checkedTrackColor = LumioTheme.colors.primary,
                        uncheckedThumbColor = LumioTheme.colors.onSurfaceVariant,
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
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(lyrics!!.plainText!!.lines()) { textLine ->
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
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Decoder Selection",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8)) {
                items(options) { (priority, title, description) ->
                    val isSelected = priority == currentPriority
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable {
                                onPrioritySelect(priority)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = LumioTheme.spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = LumioTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = description,
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = LumioTheme.colors.primary,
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
fun MoreOptionsSheet(
    uiState: org.lumio.feature.player.PlayerUiState,
    onToggleLock: () -> Unit,
    onSelectDecoder: () -> Unit,
    onSelectSleepTimer: () -> Unit,
    onSelectMediaInfo: () -> Unit,
    onToggleStats: () -> Unit,
    onDeleteClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LumioBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8)
                .padding(bottom = LumioTheme.spacing.space24),
        ) {
            Text(
                text = "Options",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            // 1. Lock Screen Action
            MoreOptionRow(
                icon = Icons.Default.Lock,
                title = "Lock Screen",
                subtitle = "Disable gestures and controls during playback",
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
            MoreOptionRow(
                icon = Icons.Default.Settings,
                title = "Decoder Engine",
                subtitle = decoderSubtitle,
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
            MoreOptionRow(
                icon = Icons.Default.Timer,
                title = "Sleep Timer",
                subtitle = timerSubtitle,
                onClick = {
                    onDismiss()
                    onSelectSleepTimer()
                },
            )

            // 4. Media Info
            MoreOptionRow(
                icon = Icons.Default.Info,
                title = "Media Information",
                subtitle = "Resolution, codecs, and stream properties",
                onClick = {
                    onDismiss()
                    onSelectMediaInfo()
                },
            )

            // 5. Stats for Nerds
            MoreOptionRow(
                icon = Icons.Default.BugReport,
                title = "Stats for Nerds (HUD)",
                subtitle = if (uiState.debugOverlayEnabled) "Enabled" else "Disabled",
                tint = if (uiState.debugOverlayEnabled) LumioTheme.colors.primary else null,
                onClick = {
                    onDismiss()
                    onToggleStats()
                },
            )

            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(vertical = LumioTheme.spacing.space8),
                color = LumioTheme.colors.outlineVariant.copy(alpha = 0.4f),
            )

            // 6. Delete File (Destructive)
            MoreOptionRow(
                icon = Icons.Default.Delete,
                title = "Delete File",
                subtitle = "Permanently remove this file from your device",
                tint = LumioTheme.colors.error,
                onClick = {
                    onDismiss()
                    onDeleteClick()
                },
            )
        }
    }
}

@Composable
private fun MoreOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: LumioTheme.colors.onSurface,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = tint ?: LumioTheme.colors.onSurface,
            )
            Text(
                text = subtitle,
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }
    }
}


