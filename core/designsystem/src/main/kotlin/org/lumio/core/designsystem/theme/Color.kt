package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color


// Core Brand Tokens: Electric Ice Cyan / Azure (2026 Flagship Lumio)
val LumioCyan = Color(0xFF38BDF8)
val LumioCyanLight = Color(0xFF7DD3FC)
val LumioCyanBright = Color(0xFF00E5FF)
val LumioCyanGlow = Color(0xFFBAE6FD)
val LumioCyanContainer = Color(0xFF082032)
val LumioOnCyanContainer = Color(0xFFD0F0FD)

// Amber Orange Brand Tokens (VLC / Cinematic Vibe for Amber Theme)
val LumioAmberOrange = Color(0xFFFF9800)
val LumioAmberOrangeLight = Color(0xFFFFB74D)
val LumioAmberOrangeDark = Color(0xFFF57C00)
val LumioAmberOrangeDeep = Color(0xFFE65100)
val LumioAmberContainer = Color(0xFF2E1A05)
val LumioOnAmberContainer = Color(0xFFFFD8A8)

// Backwards compatibility aliases
val LumioAmber = LumioAmberOrange
val LumioAmberDark = LumioAmberOrangeDark
val LumioCinematicAmber = LumioCyan
val LumioCinematicAmberLight = LumioCyanLight
val LumioCinematicAmberGlow = LumioCyanGlow
val LumioCinematicContainer = LumioCyanContainer
val LumioOnCinematicContainer = LumioOnCyanContainer
val LumioSlate = Color(0xFF8FA8BF)
val LumioSlateDark = Color(0xFF425C73)
val LumioSlateContainer = Color(0xFF202A36)
val LumioOnSlateContainer = Color(0xFFD6E3EF)

// Dark Theme: Pure Black AMOLED Palette with calibrated neutral grays
val LumioBackground = Color(0xFF000000)
val LumioSurface = Color(0xFF0C0C0E)
val LumioSurfaceDim = Color(0xFF000000)
val LumioSurfaceBright = Color(0xFF222226)
val LumioSurfaceContainerLowest = Color(0xFF000000)
val LumioSurfaceContainerLow = Color(0xFF0E0E12)
val LumioSurfaceContainer = Color(0xFF141418)
val LumioSurfaceContainerHigh = Color(0xFF1C1C22)
val LumioSurfaceContainerHighest = Color(0xFF26262E)

val LumioOnSurface = Color(0xFFFFFFFF)
val LumioOnSurfaceVariant = Color(0xFFA1A1AA)
val LumioOutline = Color(0x1FFFFFFF)
val LumioOutlineVariant = Color(0x0FFFFFFF)

val LumioPrimary = Color(0xFFFFFFFF)
val LumioOnPrimary = Color(0xFF000000)
val LumioPrimaryContainer = Color(0xFF222228)
val LumioOnPrimaryContainer = Color(0xFFFFFFFF)
val LumioBlue = LumioPrimary

val LumioSecondary = Color(0xFFD4D4D8)
val LumioOnSecondary = Color(0xFF000000)
val LumioSecondaryContainer = Color(0xFF1C1C22)

val LumioTertiary = Color(0xFFA1A1AA)
val LumioOnTertiary = Color(0xFF000000)
val LumioTertiaryContainer = Color(0xFF222228)

val LumioError = Color(0xFFFFB4AB)
val LumioOnError = Color(0xFF690005)
val LumioErrorContainer = Color(0xFF93000A)
val LumioOnErrorContainer = Color(0xFFFFDAD6)

val LumioTrueBlack = Color(0xFF000000)

// Aliases for backwards compatibility
val LumioBlackBackground = LumioBackground
val LumioBlackSurface = LumioSurface
val LumioBlackSurfaceContainerLowest = LumioSurfaceContainerLowest
val LumioBlackSurfaceContainerLow = LumioSurfaceContainerLow
val LumioBlackSurfaceContainer = LumioSurfaceContainer
val LumioBlackSurfaceContainerHigh = LumioSurfaceContainerHigh
val LumioBlackSurfaceContainerHighest = LumioSurfaceContainerHighest
val LumioBlackOnSurface = LumioOnSurface
val LumioBlackOnSurfaceVariant = LumioOnSurfaceVariant
val LumioBlackPrimary = LumioPrimary
val LumioBlackOnPrimary = LumioOnPrimary
val LumioBlackPrimaryContainer = LumioPrimaryContainer
val LumioBlackOnPrimaryContainer = LumioOnPrimaryContainer
val LumioBlackSecondary = LumioSecondary
val LumioBlackTertiary = LumioTertiary
val LumioBlackOutline = LumioOutline
val LumioBlackOutlineVariant = LumioOutlineVariant

// Light Theme: Clean Optical White + Deep Architectural Slate
val LumioLightBackground = Color(0xFFFFFFFF)
val LumioLightSurface = Color(0xFFFFFFFF)
val LumioLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LumioLightSurfaceContainerLow = Color(0xFFF8FAFC)
val LumioLightSurfaceContainer = Color(0xFFF1F5F9)
val LumioLightSurfaceContainerHigh = Color(0xFFE2E8F0)
val LumioLightSurfaceContainerHighest = Color(0xFFCBD5E1)
val LumioLightOnSurface = Color(0xFF0F172A)
val LumioLightOnSurfaceVariant = Color(0xFF64748B)
val LumioLightPrimary = Color(0xFF0F172A)
val LumioLightOnPrimary = Color(0xFFFFFFFF)
val LumioLightPrimaryContainer = Color(0xFFE2E8F0)
val LumioLightOnPrimaryContainer = Color(0xFF0F172A)
val LumioLightSecondary = Color(0xFF334155)
val LumioLightTertiary = Color(0xFF475569)
val LumioLightOutline = Color(0xFF94A3B8)
val LumioLightOutlineVariant = Color(0xFFE2E8F0)

@Immutable
data class LumioColorPalette(
    val background: Color,
    val surface: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val tertiary: Color,
    val error: Color,
    val onError: Color = Color.White,
    val outline: Color,
    val outlineVariant: Color,
    val accent: Color,
    val scrim: Color,
)

// Dynamic local: the palette changes with user appearance settings, so only the composables
// that actually read it should invalidate (a static local would re-compose the whole subtree).
val LocalLumioColors = compositionLocalOf {
    LumioDarkColorPalette
}

val LumioDarkColorPalette = LumioColorPalette(
    background = LumioBackground,
    surface = LumioSurface,
    surfaceContainerLowest = LumioSurfaceContainerLowest,
    surfaceContainerLow = LumioSurfaceContainerLow,
    surfaceContainer = LumioSurfaceContainer,
    surfaceContainerHigh = LumioSurfaceContainerHigh,
    surfaceContainerHighest = LumioSurfaceContainerHighest,
    onSurface = LumioOnSurface,
    onSurfaceVariant = LumioOnSurfaceVariant,
    primary = LumioPrimary,
    onPrimary = LumioOnPrimary,
    primaryContainer = LumioPrimaryContainer,
    onPrimaryContainer = LumioOnPrimaryContainer,
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = LumioError,
    onError = Color.White,
    outline = LumioOutline,
    outlineVariant = LumioOutlineVariant,
    accent = LumioPrimary,
    scrim = Color(0xCC000000),
)

val LumioBlackColorPalette = LumioDarkColorPalette

val LumioLightColorPalette = LumioColorPalette(
    background = LumioLightBackground,
    surface = LumioLightSurface,
    surfaceContainerLowest = LumioLightSurfaceContainerLowest,
    surfaceContainerLow = LumioLightSurfaceContainerLow,
    surfaceContainer = LumioLightSurfaceContainer,
    surfaceContainerHigh = LumioLightSurfaceContainerHigh,
    surfaceContainerHighest = LumioLightSurfaceContainerHighest,
    onSurface = LumioLightOnSurface,
    onSurfaceVariant = LumioLightOnSurfaceVariant,
    primary = LumioLightPrimary,
    onPrimary = LumioLightOnPrimary,
    primaryContainer = LumioLightPrimaryContainer,
    onPrimaryContainer = LumioLightOnPrimaryContainer,
    secondary = LumioLightSecondary,
    tertiary = LumioLightTertiary,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    outline = LumioLightOutline,
    outlineVariant = LumioLightOutlineVariant,
    accent = LumioLightPrimary,
    scrim = Color(0x660F172A),
)

val LumioAmberColorPalette = LumioDarkColorPalette

