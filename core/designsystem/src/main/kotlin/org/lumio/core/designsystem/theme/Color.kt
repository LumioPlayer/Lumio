package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Brand Tokens: Sophisticated Cool Slate / Muted Steel
val LumioSlate = Color(0xFF8FA8BF)
val LumioSlateDark = Color(0xFF425C73)
val LumioSlateContainer = Color(0xFF202A36)
val LumioOnSlateContainer = Color(0xFFD6E3EF)

// Backwards compatibility aliases
val LumioAmber = LumioSlate
val LumioAmberDark = LumioSlateDark
val LumioAmberContainer = LumioSlateContainer
val LumioOnAmberContainer = LumioOnSlateContainer

// Dark Theme: Deep charcoal surfaces, cool neutral text, muted slate secondary
val LumioBackground = Color(0xFF111317)
val LumioSurface = Color(0xFF161920)
val LumioSurfaceDim = Color(0xFF111317)
val LumioSurfaceBright = Color(0xFF333842)
val LumioSurfaceContainerLowest = Color(0xFF0C0E11)
val LumioSurfaceContainerLow = Color(0xFF14171E)
val LumioSurfaceContainer = Color(0xFF1A1E26)
val LumioSurfaceContainerHigh = Color(0xFF222732)
val LumioSurfaceContainerHighest = Color(0xFF2B313F)

val LumioOnSurface = Color(0xFFECEFF2)
val LumioOnSurfaceVariant = Color(0xFF8E98A5)
val LumioOutline = Color(0xFF5A6372)
val LumioOutlineVariant = Color(0xFF282D38)

val LumioPrimary = LumioSlate
val LumioOnPrimary = Color(0xFF0F1A24)
val LumioPrimaryContainer = LumioSlateContainer
val LumioOnPrimaryContainer = LumioOnSlateContainer
val LumioBlue = LumioSlate

val LumioSecondary = Color(0xFFC0CAD5)
val LumioOnSecondary = Color(0xFF242C33)
val LumioSecondaryContainer = Color(0xFF3A444E)

val LumioTertiary = Color(0xFFAEC2D4)
val LumioOnTertiary = Color(0xFF142432)
val LumioTertiaryContainer = Color(0xFF2A3E50)

val LumioError = Color(0xFFFFB4AB)
val LumioOnError = Color(0xFF690005)
val LumioErrorContainer = Color(0xFF93000A)
val LumioOnErrorContainer = Color(0xFFFFDAD6)

val LumioTrueBlack = Color(0xFF000000)

// Light Theme: Clean off-white background, crisp surfaces, charcoal text, slate secondary
val LumioLightBackground = Color(0xFFF6F8FA)
val LumioLightSurface = Color(0xFFFFFFFF)
val LumioLightSurfaceContainer = Color(0xFFEBEFF4)
val LumioLightSurfaceContainerLow = Color(0xFFF1F4F8)
val LumioLightSurfaceContainerHigh = Color(0xFFE2E7ED)
val LumioLightSurfaceContainerHighest = Color(0xFFD8DEE6)
val LumioLightOnSurface = Color(0xFF161A20)
val LumioLightOnSurfaceVariant = Color(0xFF647080)
val LumioLightPrimary = LumioSlateDark
val LumioLightOnPrimary = Color(0xFFFFFFFF)
val LumioLightPrimaryContainer = Color(0xFFD2E1EE)
val LumioLightOnPrimaryContainer = Color(0xFF0F2132)
val LumioLightOutline = Color(0xFF8692A2)
val LumioLightOutlineVariant = Color(0xFFCBD3DE)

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
    accent = LumioSlate,
    scrim = Color(0xCC000000),
)

val LumioBlackColorPalette = LumioColorPalette(
    background = LumioTrueBlack,
    surface = LumioTrueBlack,
    surfaceContainerLowest = LumioTrueBlack,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF242424),
    onSurface = LumioOnSurface,
    onSurfaceVariant = Color(0xFFA0A9B5),
    primary = LumioPrimary,
    onPrimary = LumioOnPrimary,
    primaryContainer = LumioPrimaryContainer,
    onPrimaryContainer = LumioOnPrimaryContainer,
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = LumioError,
    outline = Color(0xFF3E4550),
    outlineVariant = Color(0xFF22262E),
    accent = LumioSlate,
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
    primaryContainer = LumioLightPrimaryContainer,
    onPrimaryContainer = LumioLightOnPrimaryContainer,
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = Color(0xFFBA1A1A),
    outline = LumioLightOutline,
    outlineVariant = LumioLightOutlineVariant,
    accent = LumioSlateDark,
    scrim = Color(0x66000000),
)
