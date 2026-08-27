package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Hex Tokens matching DESIGN.md & Google Stitch Design System
val LumioBackground = Color(0xFF10131A)
val LumioSurface = Color(0xFF10131A)
val LumioSurfaceDim = Color(0xFF10131A)
val LumioSurfaceBright = Color(0xFF363941)
val LumioSurfaceContainerLowest = Color(0xFF0B0E15)
val LumioSurfaceContainerLow = Color(0xFF181C23)
val LumioSurfaceContainer = Color(0xFF1D2027)
val LumioSurfaceContainerHigh = Color(0xFF272A31)
val LumioSurfaceContainerHighest = Color(0xFF32353C)

val LumioOnSurface = Color(0xFFE0E2EC)
val LumioOnSurfaceVariant = Color(0xFFC1C6D6)
val LumioOutline = Color(0xFF8B919F)
val LumioOutlineVariant = Color(0xFF414754)

val LumioPrimary = Color(0xFFACC7FF)
val LumioOnPrimary = Color(0xFF002F67)
val LumioPrimaryContainer = Color(0xFF468FFF)
val LumioOnPrimaryContainer = Color(0xFF00285A)
val LumioBlue = Color(0xFF3D8BFF)

val LumioSecondary = Color(0xFFC8C6C5)
val LumioOnSecondary = Color(0xFF313030)
val LumioSecondaryContainer = Color(0xFF474746)

val LumioTertiary = Color(0xFFFFB784)
val LumioOnTertiary = Color(0xFF502500)
val LumioTertiaryContainer = Color(0xFFDF7306)

val LumioError = Color(0xFFFFB4AB)
val LumioOnError = Color(0xFF690005)
val LumioErrorContainer = Color(0xFF93000A)
val LumioOnErrorContainer = Color(0xFFFFDAD6)

val LumioTrueBlack = Color(0xFF000000)

// Light Theme Tokens
val LumioLightBackground = Color(0xFFF8F9FA)
val LumioLightSurface = Color(0xFFFFFFFF)
val LumioLightSurfaceContainer = Color(0xFFF1F3F5)
val LumioLightSurfaceContainerLow = Color(0xFFF8F9FA)
val LumioLightSurfaceContainerHigh = Color(0xFFE9ECEF)
val LumioLightSurfaceContainerHighest = Color(0xFFDEE2E6)
val LumioLightOnSurface = Color(0xFF1A1C1E)
val LumioLightOnSurfaceVariant = Color(0xFF43474E)
val LumioLightPrimary = Color(0xFF005CBD)
val LumioLightOnPrimary = Color(0xFFFFFFFF)
val LumioLightOutline = Color(0xFF74777F)
val LumioLightOutlineVariant = Color(0xFFC4C7D0)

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
    val outline: Color,
    val outlineVariant: Color,
    val accent: Color,
    val scrim: Color,
)

val LocalLumioColors = staticCompositionLocalOf {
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
    outline = LumioOutline,
    outlineVariant = LumioOutlineVariant,
    accent = LumioBlue,
    scrim = Color(0xCC000000),
)

val LumioBlackColorPalette = LumioColorPalette(
    background = LumioTrueBlack,
    surface = LumioTrueBlack,
    surfaceContainerLowest = LumioTrueBlack,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1E1E1E),
    surfaceContainerHighest = Color(0xFF282828),
    onSurface = LumioOnSurface,
    onSurfaceVariant = LumioOnSurfaceVariant,
    primary = LumioPrimary,
    onPrimary = LumioOnPrimary,
    primaryContainer = LumioPrimaryContainer,
    onPrimaryContainer = LumioOnPrimaryContainer,
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = LumioError,
    outline = LumioOutline,
    outlineVariant = LumioOutlineVariant,
    accent = LumioBlue,
    scrim = Color(0xEE000000),
)

val LumioLightColorPalette = LumioColorPalette(
    background = LumioLightBackground,
    surface = LumioLightSurface,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = LumioLightSurfaceContainerLow,
    surfaceContainer = LumioLightSurfaceContainer,
    surfaceContainerHigh = LumioLightSurfaceContainerHigh,
    surfaceContainerHighest = LumioLightSurfaceContainerHighest,
    onSurface = LumioLightOnSurface,
    onSurfaceVariant = LumioLightOnSurfaceVariant,
    primary = LumioLightPrimary,
    onPrimary = LumioLightOnPrimary,
    primaryContainer = LumioPrimaryContainer,
    onPrimaryContainer = LumioOnPrimaryContainer,
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = Color(0xFFBA1A1A),
    outline = LumioLightOutline,
    outlineVariant = LumioLightOutlineVariant,
    accent = LumioBlue,
    scrim = Color(0x66000000),
)
