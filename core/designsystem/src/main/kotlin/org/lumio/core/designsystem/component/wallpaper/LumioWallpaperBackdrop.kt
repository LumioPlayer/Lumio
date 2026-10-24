package org.lumio.core.designsystem.component.wallpaper

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import org.lumio.core.designsystem.theme.LumioTheme

import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

data class GradientPreset(
    val id: String,
    val name: String,
    val colors: List<Color>,
)

object LumioWallpaperPresets {
    val presets = listOf(
        GradientPreset(
            id = "AMOLED_NEON",
            name = "Neon Shadow",
            colors = listOf(Color(0xFF030308), Color(0xFF0F0C29), Color(0xFF040B18)),
        ),
        GradientPreset(
            id = "MIDNIGHT_PURPLE",
            name = "Velvet Plum",
            colors = listOf(Color(0xFF05010A), Color(0xFF19062B), Color(0xFF080112)),
        ),
        GradientPreset(
            id = "COSMIC_BLUE",
            name = "Deep Sapphire",
            colors = listOf(Color(0xFF010610), Color(0xFF081A33), Color(0xFF030A18)),
        ),
        GradientPreset(
            id = "SUNSET_EMBER",
            name = "Obsidian Ember",
            colors = listOf(Color(0xFF0A0402), Color(0xFF280B04), Color(0xFF0E0302)),
        ),
        GradientPreset(
            id = "EMERALD_NIGHT",
            name = "Emerald Shadows",
            colors = listOf(Color(0xFF010A05), Color(0xFF062312), Color(0xFF021008)),
        ),
        GradientPreset(
            id = "CYBERPUNK",
            name = "Cyberpunk Dusk",
            colors = listOf(Color(0xFF140216), Color(0xFF1C0524), Color(0xFF04131D)),
        ),
    )

    fun getPreset(id: String?): GradientPreset? {
        if (id?.startsWith("CUSTOM:") == true) {
            val hexes = id.removePrefix("CUSTOM:").split(",")
            val colors = hexes.mapNotNull { hex ->
                runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrNull()
            }
            if (colors.size >= 2) {
                return GradientPreset(id, "Custom Gradient", colors)
            }
        }
        return presets.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

@Composable
fun LumioWallpaperBackdrop(
    customBackgroundUri: String?,
    gradientPresetId: String?,
    dimLevel: Float,
    blurRadius: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val activePreset = remember(gradientPresetId) {
        LumioWallpaperPresets.getPreset(gradientPresetId)
    }

    val isDark = LumioTheme.colors.background.luminance() < 0.5f
    val scrimColor = if (isDark) Color.Black else Color(0xFF1E293B)

    val canHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveDim = if (!canHardwareBlur && blurRadius > 0.5f) {
        (dimLevel + (blurRadius / 25f) * 0.15f).coerceIn(0.15f, 0.95f)
    } else {
        dimLevel.coerceIn(0.15f, 0.95f)
    }

    val blurModifier = if (canHardwareBlur && blurRadius > 0.5f) {
        Modifier.blur(blurRadius.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        if (!customBackgroundUri.isNullOrBlank()) {
            AsyncImage(
                model = customBackgroundUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier),
            )
            // Contrast protection scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor.copy(alpha = effectiveDim)),
            )
        } else if (activePreset != null) {
            val gradientBrush = remember(activePreset) {
                Brush.verticalGradient(activePreset.colors)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(gradientBrush)
                    .then(blurModifier),
            )
            // Subtle ambient scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor.copy(alpha = (effectiveDim * 0.5f).coerceIn(0.1f, 0.8f))),
            )
        }

        content()
    }
}
