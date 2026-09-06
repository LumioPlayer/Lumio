package org.lumio.feature.player.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.TrackInfo
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode

@Composable
fun AudioTrackSheet(
    tracks: List<TrackInfo>,
    selectedTrackId: String?,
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
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Subtitles",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            // Off Option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable {
                        onTrackSelect(null)
                        onDismiss()
                    }
                    .padding(vertical = LumioTheme.spacing.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Off",
                    style = LumioTheme.typography.bodyLarge,
                    color = if (selectedTrackId == null) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                )
                if (selectedTrackId == null) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                    )
                }
            }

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
                        Text(
                            text = track.label ?: track.language ?: "Subtitle ${track.id}",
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

            Button(
                onClick = {
                    clipboardManager.setText(AnnotatedString(mediaInfoText))
                    copied = true
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumioTheme.colors.surfaceContainerHigh,
                    contentColor = LumioTheme.colors.primary,
                ),
            ) {
                Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(LumioTheme.spacing.space8))
                Text(text = if (copied) "Copied to Clipboard!" else "Copy Media Info")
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
fun QueueSheet(
    queue: List<MediaItem>,
    currentIndex: Int,
    onTrackSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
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
                    text = "Playing Queue",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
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
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space4),
                ) {
                    itemsIndexed(queue, key = { index, item -> "${item.id}_$index" }) { index, item ->
                        val isPlaying = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isPlaying) LumioTheme.colors.primaryContainer.copy(alpha = 0.4f)
                                    else Color.Transparent,
                                )
                                .clickable {
                                    onTrackSelect(index)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.width(28.dp),
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = LumioTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = item.artist ?: item.album
                                if (!sub.isNullOrBlank()) {
                                    Text(
                                        text = sub,
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (isPlaying) {
                                Icon(
                                    imageVector = Icons.Default.Audiotrack,
                                    contentDescription = "Playing",
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(18.dp),
                                )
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
fun LyricsSheet(
    mediaItem: MediaItem?,
    onDismiss: () -> Unit,
) {
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Lyrics",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                modifier = Modifier.align(Alignment.Start),
            )

            Spacer(modifier = Modifier.height(32.dp))

            Icon(
                imageVector = Icons.Default.Audiotrack,
                contentDescription = null,
                tint = LumioTheme.colors.primary.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = mediaItem?.title ?: "Track",
                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = mediaItem?.artist ?: "Unknown Artist",
                style = LumioTheme.typography.bodyMedium,
                color = LumioTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumioTheme.colors.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Text(
                    text = "No synchronized lyrics file found for this track.\nPlace an .lrc file in the same folder with the same name to see synced lyrics.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(20.dp),
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
