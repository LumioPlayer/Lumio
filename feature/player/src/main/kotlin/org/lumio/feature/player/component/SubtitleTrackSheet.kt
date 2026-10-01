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


@Composable
fun SubtitleTrackSheet(
    uiState: PlayerUiState,
    initialTab: Int = 0,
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
    var selectedTab by remember { mutableStateOf(initialTab) }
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
