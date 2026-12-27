package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Instagram Brand Tokens
val InstagramBlue = Color(0xFF0095F6)
val InstagramAlertRed = Color(0xFFED4956)
val InstagramStoryGradientColors = listOf(
    Color(0xFFFBAA47),
    Color(0xFFD91A46),
    Color(0xFFA60F93),
)
val InstagramStoryBrush = Brush.linearGradient(InstagramStoryGradientColors)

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

// Dark Theme: Ultra-deep black calibrated palette (#050505 base)
val LumioBackground = Color(0xFF050505)
val LumioSurface = Color(0xFF050505)
val LumioSurfaceDim = Color(0xFF050505)
val LumioSurfaceBright = Color(0xFF282828)
val LumioSurfaceContainerLowest = Color(0xFF0C0C0C)
val LumioSurfaceContainerLow = Color(0xFF121212)
val LumioSurfaceContainer = Color(0xFF181818)
val LumioSurfaceContainerHigh = Color(0xFF1F1F1F)
val LumioSurfaceContainerHighest = Color(0xFF282828)

val LumioOnSurface = Color(0xFFF5F5F5)
val LumioOnSurfaceVariant = Color(0xFFA0A0A0)
val LumioOutline = Color(0x26FFFFFF)
val LumioOutlineVariant = Color(0xFF282828)

val LumioPrimary = Color(0xFFFFFFFF)
val LumioOnPrimary = Color(0xFF050505)
val LumioPrimaryContainer = Color(0xFF1C1C1E)
val LumioOnPrimaryContainer = Color(0xFFF5F5F5)
val LumioBlue = InstagramBlue

val LumioSecondary = Color(0xFFD4D4D8)
val LumioOnSecondary = Color(0xFF121212)
val LumioSecondaryContainer = Color(0xFF242424)

val LumioTertiary = Color(0xFFA8A8A8)
val LumioOnTertiary = Color(0xFF121212)
val LumioTertiaryContainer = Color(0xFF2C2C2C)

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

// Light Theme: Anti-glare optical white + calibrated neutral grays
val LumioLightBackground = Color(0xFFFAFAFA)
val LumioLightSurface = Color(0xFFFFFFFF)
val LumioLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LumioLightSurfaceContainerLow = Color(0xFFF5F5F5)
val LumioLightSurfaceContainer = Color(0xFFEEEEEE)
val LumioLightSurfaceContainerHigh = Color(0xFFE0E0E0)
val LumioLightSurfaceContainerHighest = Color(0xFFD6D6D6)
val LumioLightOnSurface = Color(0xFF111111)
val LumioLightOnSurfaceVariant = Color(0xFF707070)
val LumioLightPrimary = Color(0xFF111111)
val LumioLightOnPrimary = Color(0xFFFFFFFF)
val LumioLightPrimaryContainer = Color(0xFFE0E0E0)
val LumioLightOnPrimaryContainer = Color(0xFF111111)
val LumioLightSecondary = Color(0xFF262626)
val LumioLightTertiary = Color(0xFF707070)
val LumioLightOutline = Color(0x26000000)
val LumioLightOutlineVariant = Color(0xFFDBDBDB)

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

val LocalLumioColors = compositionLocalOf {
    LumioDarkColorPalette
}

val LumioDarkColorPalette = LumioColorPalette(
    background = Color(0xFF050505),
    surface = Color(0xFF050505),
    surfaceContainerLowest = Color(0xFF0C0C0C),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF181818),
    surfaceContainerHigh = Color(0xFF1F1F1F),
    surfaceContainerHighest = Color(0xFF282828),
    onSurface = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFFA0A0A0),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF050505),
    primaryContainer = Color(0xFF1C1C1E),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = LumioError,
    onError = Color.White,
    outline = Color(0x26FFFFFF),
    outlineVariant = Color(0xFF282828),
    accent = Color(0xFF0095F6),
    scrim = Color(0xCC000000),
)

val LumioBlackColorPalette = LumioColorPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF262626),
    onSurface = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFFA8A8A8),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1C1C1E),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = LumioError,
    onError = Color.White,
    outline = Color(0x26FFFFFF),
    outlineVariant = Color(0xFF262626),
    accent = Color(0xFF0095F6),
    scrim = Color(0xCC000000),
)

val LumioLightColorPalette = LumioColorPalette(
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F5F5),
    surfaceContainer = Color(0xFFEEEEEE),
    surfaceContainerHigh = Color(0xFFE0E0E0),
    surfaceContainerHighest = Color(0xFFD6D6D6),
    onSurface = Color(0xFF111111),
    onSurfaceVariant = Color(0xFF707070),
    primary = Color(0xFF111111),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E0E0),
    onPrimaryContainer = Color(0xFF111111),
    secondary = LumioLightSecondary,
    tertiary = LumioLightTertiary,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    outline = Color(0x26000000),
    outlineVariant = Color(0xFFDBDBDB),
    accent = Color(0xFF0095F6),
    scrim = Color(0x660F172A),
)

val LumioAmberColorPalette = LumioDarkColorPalette
