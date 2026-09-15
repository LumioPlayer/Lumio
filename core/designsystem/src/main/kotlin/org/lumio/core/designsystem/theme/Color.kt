package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Brand Tokens: Sophisticated Cool Slate / Muted Steel
val LumioSlate = Color(0xFF8FA8BF)
val LumioSlateDark = Color(0xFF425C73)
val LumioSlateContainer = Color(0xFF202A36)
val LumioOnSlateContainer = Color(0xFFD6E3EF)

// Amber Orange Brand Tokens (VLC / Cinematic Vibe)
val LumioAmberOrange = Color(0xFFFF9800)
val LumioAmberOrangeLight = Color(0xFFFFB74D)
val LumioAmberOrangeDark = Color(0xFFF57C00)
val LumioAmberOrangeDeep = Color(0xFFE65100)
val LumioAmberContainer = Color(0xFF2E1A05)
val LumioOnAmberContainer = Color(0xFFFFD8A8)

// Backwards compatibility alias
val LumioAmber = LumioAmberOrange
val LumioAmberDark = LumioAmberOrangeDark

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

// Pure Black Theme: Pure AMOLED Black, floating content, hairline borders
val LumioBlackBackground = LumioTrueBlack
val LumioBlackSurface = LumioTrueBlack
val LumioBlackSurfaceContainerLowest = LumioTrueBlack
val LumioBlackSurfaceContainerLow = LumioTrueBlack
val LumioBlackSurfaceContainer = Color(0xFF080808)
val LumioBlackSurfaceContainerHigh = Color(0xFF121212)
val LumioBlackSurfaceContainerHighest = Color(0xFF1A1A1A)
val LumioBlackOnSurface = Color(0xFFF8FAFC)
val LumioBlackOnSurfaceVariant = Color(0xFF94A3B8)
val LumioBlackPrimary = Color(0xFFFFFFFF)
val LumioBlackOnPrimary = Color(0xFF000000)
val LumioBlackPrimaryContainer = Color(0xFF222222)
val LumioBlackOnPrimaryContainer = Color(0xFFFFFFFF)
val LumioBlackSecondary = Color(0xFF94A3B8)
val LumioBlackTertiary = Color(0xFFCBD5E1)
val LumioBlackOutline = Color(0xFF242424)
val LumioBlackOutlineVariant = Color(0xFF141414)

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
val LumioLightOutline = Color(0xFFCBD5E1)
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
    onError = Color.White,
    outline = LumioOutline,
    outlineVariant = LumioOutlineVariant,
    accent = LumioSlate,
    scrim = Color(0xCC000000),
)

val LumioBlackColorPalette = LumioColorPalette(
    background = LumioBlackBackground,
    surface = LumioBlackSurface,
    surfaceContainerLowest = LumioBlackSurfaceContainerLowest,
    surfaceContainerLow = LumioBlackSurfaceContainerLow,
    surfaceContainer = LumioBlackSurfaceContainer,
    surfaceContainerHigh = LumioBlackSurfaceContainerHigh,
    surfaceContainerHighest = LumioBlackSurfaceContainerHighest,
    onSurface = LumioBlackOnSurface,
    onSurfaceVariant = LumioBlackOnSurfaceVariant,
    primary = LumioBlackPrimary,
    onPrimary = LumioBlackOnPrimary,
    primaryContainer = LumioBlackPrimaryContainer,
    onPrimaryContainer = LumioBlackOnPrimaryContainer,
    secondary = LumioBlackSecondary,
    tertiary = LumioBlackTertiary,
    error = LumioError,
    onError = Color.White,
    outline = LumioBlackOutline,
    outlineVariant = LumioBlackOutlineVariant,
    accent = LumioBlackPrimary,
    scrim = Color(0xF0000000),
)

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

// Amber Palette Surfaces (Warm Obsidian Charcoal Undertones - VLC Cinematic Vibe)
val LumioAmberBackground = Color(0xFF100F0D)
val LumioAmberSurface = Color(0xFF171512)
val LumioAmberSurfaceDim = Color(0xFF100F0D)
val LumioAmberSurfaceBright = Color(0xFF353028)
val LumioAmberSurfaceContainerLowest = Color(0xFF0C0B0A)
val LumioAmberSurfaceContainerLow = Color(0xFF141310)
val LumioAmberSurfaceContainer = Color(0xFF1E1B17)
val LumioAmberSurfaceContainerHigh = Color(0xFF28241F)
val LumioAmberSurfaceContainerHighest = Color(0xFF332F28)

val LumioAmberOnSurface = Color(0xFFF5EFE6)
val LumioAmberOnSurfaceVariant = Color(0xFFA69E92)
val LumioAmberOutline = Color(0xFF61594F)
val LumioAmberOutlineVariant = Color(0xFF2F2A24)

val LumioAmberColorPalette = LumioColorPalette(
    background = LumioAmberBackground,
    surface = LumioAmberSurface,
    surfaceContainerLowest = LumioAmberSurfaceContainerLowest,
    surfaceContainerLow = LumioAmberSurfaceContainerLow,
    surfaceContainer = LumioAmberSurfaceContainer,
    surfaceContainerHigh = LumioAmberSurfaceContainerHigh,
    surfaceContainerHighest = LumioAmberSurfaceContainerHighest,
    onSurface = LumioAmberOnSurface,
    onSurfaceVariant = LumioAmberOnSurfaceVariant,
    primary = LumioAmberOrange,
    onPrimary = Color(0xFF381E00),
    primaryContainer = LumioAmberContainer,
    onPrimaryContainer = LumioOnAmberContainer,
    secondary = LumioAmberOrangeLight,
    tertiary = Color(0xFFFFCC80),
    error = LumioError,
    onError = Color.White,
    outline = LumioAmberOutline,
    outlineVariant = LumioAmberOutlineVariant,
    accent = LumioAmberOrange,
    scrim = Color(0xCC0F0E0D),
)
