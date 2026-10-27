package org.lumio.core.designsystem.component.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem

/**
 * Extracts a clean typographic lettermark from the title, stripping leading track numbers,
 * special characters, or file extensions.
 */
fun extractMediaInitial(title: String): String {
    val clean = title.trim()
        .replace(Regex("^[0-9\\s\\-_.]+"), "") // Remove leading track numbers like "01 - " or "02."
        .trim()
    val char = clean.firstOrNull { it.isLetter() }
        ?: clean.firstOrNull { it.isDigit() }
        ?: title.firstOrNull { it.isLetterOrDigit() }
    return (char?.uppercaseChar() ?: '♪').toString()
}

/**
 * Extracts the file format / resolution badge (e.g. FLAC, WAV, MP3, 1080p, MKV).
 */
fun extractFormatBadge(mediaItem: MediaItem): String? {
    if (!mediaItem.formattedResolution.isNullOrBlank()) {
        return mediaItem.formattedResolution
    }
    if (!mediaItem.container.isNullOrBlank()) {
        return mediaItem.container?.uppercase()
    }
    val ext = (mediaItem.path.ifBlank { mediaItem.uri }).substringAfterLast('.', "")
    if (ext.isNotBlank() && ext.length in 2..5 && !ext.contains("/")) {
        return ext.uppercase()
    }
    return null
}

/**
 * Modern, deterministic artwork placeholder displayed when media files have no embedded album art
 * or video thumbnail. Uses curated duotone gradients, typographic monograms, and format badges.
 */
@Composable
fun MediaArtworkPlaceholder(
    mediaItem: MediaItem,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val initial = remember(mediaItem.title) {
        extractMediaInitial(mediaItem.title)
    }
    val formatBadge = remember(mediaItem.id, mediaItem.container, mediaItem.formattedResolution, mediaItem.path) {
        extractFormatBadge(mediaItem)
    }
    val isLosslessAudio = remember(mediaItem.container, mediaItem.audioCodec, mediaItem.path) {
        val s = (mediaItem.container ?: "") + " " + (mediaItem.audioCodec ?: "") + " " + mediaItem.path
        val lower = s.lowercase()
        lower.contains("flac") || lower.contains("wav") || lower.contains("alac") || lower.contains("aiff")
    }

    val containerHigh = LumioTheme.colors.surfaceContainerHigh
    val surfaceContainer = LumioTheme.colors.surfaceContainer
    val themeGradient = remember(containerHigh, surfaceContainer) {
        Brush.linearGradient(
            colors = listOf(containerHigh, surfaceContainer),
            start = Offset.Zero,
            end = Offset.Infinite,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeGradient),
        contentAlignment = Alignment.Center,
    ) {
        if (isCompact) {
            // Compact Mode (for list rows ~44dp - 62dp)
            if (mediaItem.isAudio) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        } else {
            // Full Card Mode (for grid cards & hero media)
            if (mediaItem.isAudio) {
                // Sleek Frosted Glass Center Music Note Icon
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
            } else {
                // Video Card: Cinematic play emblem
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // Top-Start Format Micro-Badge (e.g. FLAC, WAV, MP3, 1080p, MKV)
            if (!formatBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isLosslessAudio) Color(0xFFD4A017).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(
                        0.5.dp,
                        if (isLosslessAudio) Color(0xFFFFE082).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = formatBadge,
                        style = LumioTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp,
                        ),
                        color = if (isLosslessAudio) Color(0xFF140D00) else Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}
