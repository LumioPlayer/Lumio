package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Curated theme presets designed specifically for Lumio's cinema and high-fidelity media experience.
 */
@Immutable
data class AppThemePreset(
    val id: String,
    val name: String,
    val description: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val folderColor: Color,
    val primaryHex: String,
    val folderHex: String,
)

val AppThemePresets = listOf(
    AppThemePreset(
        id = "default",
        name = "Lumio Classic",
        description = "Signature electric blue accent with balanced neutral tones",
        primary = Color(0xFF3B82F6),
        secondary = Color(0xFF60A5FA),
        tertiary = Color(0xFF93C5FD),
        folderColor = Color(0xFF71717A),
        primaryHex = "#3B82F6",
        folderHex = "#71717A",
    ),
    AppThemePreset(
        id = "cinema_ember",
        name = "Cinema Ember",
        description = "Warm theater glow inspired by film projectors and dusk",
        primary = Color(0xFFFF5722),
        secondary = Color(0xFFFF8A65),
        tertiary = Color(0xFFFFAB91),
        folderColor = Color(0xFFE65100),
        primaryHex = "#FF5722",
        folderHex = "#E65100",
    ),
    AppThemePreset(
        id = "emerald_forest",
        name = "Emerald Forest",
        description = "Lush botanical greens with natural, calming tones",
        primary = Color(0xFF10B981),
        secondary = Color(0xFF34D399),
        tertiary = Color(0xFF6EE7B7),
        folderColor = Color(0xFF059669),
        primaryHex = "#10B981",
        folderHex = "#059669",
    ),
    AppThemePreset(
        id = "ocean_depths",
        name = "Ocean Depths",
        description = "Deep cyan and aqua tones reflecting marine vistas",
        primary = Color(0xFF06B6D4),
        secondary = Color(0xFF22D3EE),
        tertiary = Color(0xFF67E8F9),
        folderColor = Color(0xFF0891B2),
        primaryHex = "#06B6D4",
        folderHex = "#0891B2",
    ),
    AppThemePreset(
        id = "sunset_amber",
        name = "Sunset Amber",
        description = "Rich golden amber with vibrant twilight highlights",
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFFFBBF24),
        tertiary = Color(0xFFFCD34D),
        folderColor = Color(0xFFD97706),
        primaryHex = "#F59E0B",
        folderHex = "#D97706",
    ),
    AppThemePreset(
        id = "neon_violet",
        name = "Neon Violet",
        description = "Vivid synthwave purple with luminous accents",
        primary = Color(0xFF8B5CF6),
        secondary = Color(0xFFA78BFA),
        tertiary = Color(0xFFC4B5FD),
        folderColor = Color(0xFF7C3AED),
        primaryHex = "#8B5CF6",
        folderHex = "#7C3AED",
    ),
    AppThemePreset(
        id = "rose_pine",
        name = "Rosé Pine",
        description = "Soft blossom pink with refined warmth and elegance",
        primary = Color(0xFFEC4899),
        secondary = Color(0xFFF472B6),
        tertiary = Color(0xFFF9A8D4),
        folderColor = Color(0xFFDB2777),
        primaryHex = "#EC4899",
        folderHex = "#DB2777",
    ),
    AppThemePreset(
        id = "monochrome_slate",
        name = "Monochrome Slate",
        description = "Clean minimalist slate for a distraction-free media experience",
        primary = Color(0xFF94A3B8),
        secondary = Color(0xFFCBD5E1),
        tertiary = Color(0xFFE2E8F0),
        folderColor = Color(0xFF64748B),
        primaryHex = "#94A3B8",
        folderHex = "#64748B",
    ),
)

fun getAppThemePreset(id: String?): AppThemePreset {
    return AppThemePresets.firstOrNull { it.id.equals(id, ignoreCase = true) }
        ?: AppThemePresets.first()
}
