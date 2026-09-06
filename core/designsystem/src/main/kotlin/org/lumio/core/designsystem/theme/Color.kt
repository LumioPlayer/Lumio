package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Brand Tokens: Warm Amber, Charcoal & Sand/Cream
val LumioAmber = Color(0xFFFF7A22)
val LumioAmberDark = Color(0xFFE65C00)
val LumioAmberContainer = Color(0xFF3D1E05)
val LumioOnAmberContainer = Color(0xFFFFDCBE)

// Dark Theme: Deep charcoal surfaces, warm cream text, muted slate secondary
val LumioBackground = Color(0xFF111317)
val LumioSurface = Color(0xFF161920)
val LumioSurfaceDim = Color(0xFF111317)
val LumioSurfaceBright = Color(0xFF333842)
val LumioSurfaceContainerLowest = Color(0xFF0C0E11)
val LumioSurfaceContainerLow = Color(0xFF14171E)
val LumioSurfaceContainer = Color(0xFF1A1E26)
val LumioSurfaceContainerHigh = Color(0xFF222732)
val LumioSurfaceContainerHighest = Color(0xFF2B313F)

val LumioOnSurface = Color(0xFFF0EBE6)
val LumioOnSurfaceVariant = Color(0xFF8E95A2)
val LumioOutline = Color(0xFF5E6573)
val LumioOutlineVariant = Color(0xFF282D38)

val LumioPrimary = LumioAmber
val LumioOnPrimary = Color(0xFF240E00)
val LumioPrimaryContainer = LumioAmberContainer
val LumioOnPrimaryContainer = LumioOnAmberContainer
val LumioBlue = LumioAmber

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

// Light Theme: Warm off-white / cream background, soft sand surfaces, charcoal text, slate secondary
val LumioLightBackground = Color(0xFFF7F4EE)
val LumioLightSurface = Color(0xFFFFFFFF)
val LumioLightSurfaceContainer = Color(0xFFECE6DD)
val LumioLightSurfaceContainerLow = Color(0xFFF3EFE7)
val LumioLightSurfaceContainerHigh = Color(0xFFE3DCD3)
val LumioLightSurfaceContainerHighest = Color(0xFFD9D2C7)
val LumioLightOnSurface = Color(0xFF17191D)
val LumioLightOnSurfaceVariant = Color(0xFF6D7380)
val LumioLightPrimary = LumioAmberDark
val LumioLightOnPrimary = Color(0xFFFFFFFF)
val LumioLightOutline = Color(0xFF8B919D)
val LumioLightOutlineVariant = Color(0xFFCEC8BD)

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
    accent = LumioAmber,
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
    accent = LumioAmber,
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
    primaryContainer = Color(0xFFFFDCBE),
    onPrimaryContainer = Color(0xFF381600),
    secondary = LumioSecondary,
    tertiary = LumioTertiary,
    error = Color(0xFFBA1A1A),
    outline = LumioLightOutline,
    outlineVariant = LumioLightOutlineVariant,
    accent = LumioAmberDark,
    scrim = Color(0x66000000),
)
