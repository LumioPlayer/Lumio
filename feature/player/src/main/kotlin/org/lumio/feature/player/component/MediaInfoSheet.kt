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
