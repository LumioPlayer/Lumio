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
import kotlin.math.abs

/**
 * Curated gradient palettes with rich, modern tones and high-contrast accents.
 */
data class PlaceholderPalette(
    val topColor: Color,
    val bottomColor: Color,
    val accentColor: Color,
    val watermarkColor: Color = Color.White.copy(alpha = 0.15f),
)

val PLACEHOLDER_PALETTES = listOf(
    // 0. Electric Violet to Deep Plum
    PlaceholderPalette(Color(0xFF4A148C), Color(0xFF1A0033), Color(0xFFE1BEE7)),
    // 1. Midnight Teal to Deep Pine
    PlaceholderPalette(Color(0xFF004D40), Color(0xFF001A15), Color(0xFF80CBC4)),
    // 2. Sunset Crimson to Dark Burgundy
    PlaceholderPalette(Color(0xFF880E4F), Color(0xFF2B0014), Color(0xFFFF80AB)),
    // 3. Deep Cobalt to Midnight Navy
    PlaceholderPalette(Color(0xFF0D47A1), Color(0xFF041530), Color(0xFF90CAF9)),
    // 4. Burnt Amber to Warm Charcoal
    PlaceholderPalette(Color(0xFFE65100), Color(0xFF260D00), Color(0xFFFFCC80)),
    // 5. Emerald Forest to Deep Slate
    PlaceholderPalette(Color(0xFF1B5E20), Color(0xFF0A220C), Color(0xFFA5D6A7)),
    // 6. Cyber Azure to Deep Space Blue
    PlaceholderPalette(Color(0xFF0277BD), Color(0xFF012136), Color(0xFF81D4FA)),
    // 7. Royal Amethyst to Obsidian
    PlaceholderPalette(Color(0xFF6A1B9A), Color(0xFF1F0030), Color(0xFFCE93D8)),
    // 8. Wine Red to Dark Espresso
    PlaceholderPalette(Color(0xFFB71C1C), Color(0xFF2E0404), Color(0xFFFF8A80)),
    // 9. Steel Titanium to Obsidian
    PlaceholderPalette(Color(0xFF37474F), Color(0xFF10171A), Color(0xFFCFD8DC)),
)

fun getPlaceholderPalette(seed: String): PlaceholderPalette {
    val hash = abs(seed.hashCode())
    return PLACEHOLDER_PALETTES[hash % PLACEHOLDER_PALETTES.size]
}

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
    val palette = remember(mediaItem.id, mediaItem.title) {
        getPlaceholderPalette(mediaItem.id.ifBlank { mediaItem.title })
    }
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
