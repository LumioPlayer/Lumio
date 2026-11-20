package org.lumio.core.designsystem.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import org.lumio.core.model.appearance.ScrubberStyle
import org.lumio.core.model.appearance.TimeDisplayMode

enum class ThemeMode {
    System,
    Light,
    Dark,
}

private val DarkColorScheme = darkColorScheme(
    primary = LumioPrimary,
    onPrimary = LumioOnPrimary,
    primaryContainer = LumioPrimaryContainer,
    onPrimaryContainer = LumioOnPrimaryContainer,
    secondary = LumioSecondary,
    onSecondary = LumioOnSecondary,
    secondaryContainer = LumioSecondaryContainer,
    tertiary = LumioTertiary,
    onTertiary = LumioOnTertiary,
    tertiaryContainer = LumioTertiaryContainer,
    background = LumioBackground,
    onBackground = LumioOnSurface,
    surface = LumioSurface,
    onSurface = LumioOnSurface,
    surfaceVariant = LumioSurfaceContainerHighest,
    onSurfaceVariant = LumioOnSurfaceVariant,
    surfaceContainerLowest = LumioSurfaceContainerLowest,
    surfaceContainerLow = LumioSurfaceContainerLow,
    surfaceContainer = LumioSurfaceContainer,
    surfaceContainerHigh = LumioSurfaceContainerHigh,
    surfaceContainerHighest = LumioSurfaceContainerHighest,
    outline = LumioOutline,
    outlineVariant = LumioOutlineVariant,
    error = LumioError,
    onError = LumioOnError,
    errorContainer = LumioErrorContainer,
    onErrorContainer = LumioOnErrorContainer,
)

private val LightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = LumioLightPrimary,
    onPrimary = LumioLightOnPrimary,
    primaryContainer = LumioLightPrimaryContainer,
    onPrimaryContainer = LumioLightOnPrimaryContainer,
    secondary = LumioLightSecondary,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = LumioLightSurfaceContainerHigh,
    tertiary = LumioLightTertiary,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = LumioLightSurfaceContainer,
    background = LumioLightBackground,
    onBackground = LumioLightOnSurface,
    surface = LumioLightSurface,
    onSurface = LumioLightOnSurface,
    surfaceVariant = LumioLightSurfaceContainerHighest,
    onSurfaceVariant = LumioLightOnSurfaceVariant,
    surfaceContainerLowest = LumioLightSurfaceContainerLowest,
    surfaceContainerLow = LumioLightSurfaceContainerLow,
    surfaceContainer = LumioLightSurfaceContainer,
    surfaceContainerHigh = LumioLightSurfaceContainerHigh,
    surfaceContainerHighest = LumioLightSurfaceContainerHighest,
    outline = LumioLightOutline,
    outlineVariant = LumioLightOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

val LocalLumioFolderColor = androidx.compose.runtime.compositionLocalOf<Color?> { null }
val LocalLumioCardGlassmorphism = androidx.compose.runtime.compositionLocalOf<Boolean> { false }
val LocalLumioPureBlackOled = androidx.compose.runtime.compositionLocalOf<Boolean> { false }
val LocalLumioHasCustomBackdrop = androidx.compose.runtime.compositionLocalOf<Boolean> { false }
val LocalLumioTimeDisplayMode = androidx.compose.runtime.compositionLocalOf { TimeDisplayMode.ELAPSED_TOTAL }
val LocalLumioScrubberStyle = androidx.compose.runtime.compositionLocalOf { ScrubberStyle.CAPSULE }
val LocalLumioShowTechnicalBadges = androidx.compose.runtime.compositionLocalOf<Boolean> { true }
val LocalMiniPlayerPadding = androidx.compose.runtime.compositionLocalOf<androidx.compose.ui.unit.Dp> { 0.dp }

fun ensureReadableAccent(color: Color, isDark: Boolean): Color {
    var adjusted = color
    var iterations = 0
    if (!isDark) {
        while (adjusted.luminance() > 0.40f && iterations < 20) {
            adjusted = Color(
                red = (adjusted.red * 0.92f).coerceIn(0f, 1f),
                green = (adjusted.green * 0.92f).coerceIn(0f, 1f),
                blue = (adjusted.blue * 0.92f).coerceIn(0f, 1f),
                alpha = color.alpha,
            )
            iterations++
        }
    } else {
        while (adjusted.luminance() < 0.15f && iterations < 20) {
            adjusted = Color(
                red = (adjusted.red * 1.15f + 0.04f).coerceIn(0f, 1f),
                green = (adjusted.green * 1.15f + 0.04f).coerceIn(0f, 1f),
                blue = (adjusted.blue * 1.15f + 0.04f).coerceIn(0f, 1f),
                alpha = color.alpha,
            )
            iterations++
        }
    }
    return adjusted
}

@Composable
fun LumioTheme(
    themeMode: ThemeMode = ThemeMode.System,
    dynamicColor: Boolean = false,
    customAccentColor: Color? = null,
    customFolderColor: Color? = null,
    cardGlassmorphism: Boolean = false,
    pureBlackOled: Boolean = false,
    hasCustomBackdrop: Boolean = false,
    timeDisplayMode: TimeDisplayMode = TimeDisplayMode.ELAPSED_TOTAL,
    scrubberStyle: ScrubberStyle = ScrubberStyle.CAPSULE,
    showTechnicalBadges: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.System -> isSystemDark
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
    }

    // Every one of these derivations used to be recomputed on every recomposition of the theme
    // wrapper (which sits at the root, so that is every frame in practice). Memoize them on
    // their actual inputs instead: they only change when a theme setting changes.
    val safeAccentColor = remember(customAccentColor, isDark) {
        customAccentColor?.let { ensureReadableAccent(it, isDark) }
    }

    val rawColorScheme = remember(dynamicColor, isDark, context) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            isDark -> DarkColorScheme
            else -> LightColorScheme
        }
    }

    val colorScheme = remember(rawColorScheme, safeAccentColor, dynamicColor, isDark, pureBlackOled) {
        if (safeAccentColor != null && !dynamicColor) {
            val dynamicOnPrimary = if (safeAccentColor.luminance() > 0.5f) Color(0xFF0F172A) else Color.White
            val base = rawColorScheme.copy(
                primary = safeAccentColor,
                onPrimary = dynamicOnPrimary,
                primaryContainer = safeAccentColor.copy(alpha = 0.22f),
                onPrimaryContainer = safeAccentColor,
                secondaryContainer = safeAccentColor.copy(alpha = 0.15f),
                outlineVariant = safeAccentColor.copy(alpha = 0.35f),
            )
            if (isDark && pureBlackOled) {
                base.copy(
                    surface = Color.Black,
                    background = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0C0C0C),
                    surfaceContainer = Color(0xFF141414),
                    surfaceContainerHigh = Color(0xFF1C1C1C),
                    surfaceContainerHighest = Color(0xFF242424),
                    outlineVariant = Color(0xFF333333),
                )
            } else {
                base
            }
        } else if (isDark && pureBlackOled) {
            rawColorScheme.copy(
                surface = Color.Black,
                background = Color.Black,
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF0C0C0C),
                surfaceContainer = Color(0xFF141414),
                surfaceContainerHigh = Color(0xFF1C1C1C),
                surfaceContainerHighest = Color(0xFF242424),
                outlineVariant = Color(0xFF333333),
            )
        } else {
            rawColorScheme
        }
    }

    val isDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val basePalette = if (isDark) LumioDarkColorPalette else LumioLightColorPalette

    val lumioPalette = remember(isDynamic, basePalette, colorScheme, safeAccentColor) {
        if (isDynamic) {
            basePalette.copy(
                background = colorScheme.background,
                surface = colorScheme.surface,
                surfaceContainerLowest = colorScheme.surfaceContainerLowest,
                surfaceContainerLow = colorScheme.surfaceContainerLow,
                surfaceContainer = colorScheme.surfaceContainer,
                surfaceContainerHigh = colorScheme.surfaceContainerHigh,
                surfaceContainerHighest = colorScheme.surfaceContainerHighest,
                onSurface = colorScheme.onSurface,
                onSurfaceVariant = colorScheme.onSurfaceVariant,
                primary = colorScheme.primary,
                onPrimary = colorScheme.onPrimary,
                primaryContainer = colorScheme.primaryContainer,
                onPrimaryContainer = colorScheme.onPrimaryContainer,
                secondary = colorScheme.secondary,
                tertiary = colorScheme.tertiary,
                error = colorScheme.error,
                onError = colorScheme.onError,
                outline = colorScheme.outline,
                outlineVariant = colorScheme.outlineVariant,
                accent = colorScheme.primary,
                scrim = colorScheme.scrim,
            )
        } else if (safeAccentColor != null) {
            val dynamicOnPrimary = if (safeAccentColor.luminance() > 0.5f) Color(0xFF0F172A) else Color.White
            basePalette.copy(
                primary = safeAccentColor,
                onPrimary = dynamicOnPrimary,
                accent = safeAccentColor,
                primaryContainer = safeAccentColor.copy(alpha = 0.18f),
                onPrimaryContainer = safeAccentColor,
            )
        } else {
            basePalette
        }
    }

    val oledAdjustedPalette = remember(isDark, pureBlackOled, lumioPalette) {
        if (isDark && pureBlackOled) {
            lumioPalette.copy(
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
                surfaceContainerLowest = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF0A0A0A),
                surfaceContainer = Color(0xFF121212),
                surfaceContainerHigh = Color(0xFF181818),
                surfaceContainerHighest = Color(0xFF262626),
                outlineVariant = Color(0xFF333333),
                scrim = Color(0xCC000000),
            )
        } else {
            lumioPalette
        }
    }

    val finalPalette = remember(cardGlassmorphism, oledAdjustedPalette) {
        if (cardGlassmorphism) {
            oledAdjustedPalette.copy(
                surfaceContainerLowest = oledAdjustedPalette.surfaceContainerLowest.copy(alpha = 0.80f),
                surfaceContainerLow = oledAdjustedPalette.surfaceContainerLow.copy(alpha = 0.82f),
                surfaceContainer = oledAdjustedPalette.surfaceContainer.copy(alpha = 0.84f),
                surfaceContainerHigh = oledAdjustedPalette.surfaceContainerHigh.copy(alpha = 0.88f),
                surfaceContainerHighest = oledAdjustedPalette.surfaceContainerHighest.copy(alpha = 0.90f),
            )
        } else {
            oledAdjustedPalette
        }
    }

    val spacing = remember { LumioSpacing() }
    val customShapes = remember { LumioCustomShapes() }
    val customTypography = remember { LumioCustomTypography() }
    val adaptiveTokens = rememberAdaptiveLayoutTokens()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLumioColors provides finalPalette,
        LocalLumioSpacing provides spacing,
        LocalLumioCustomShapes provides customShapes,
        LocalLumioCustomTypography provides customTypography,
        LocalLumioFolderColor provides customFolderColor,
        LocalLumioCardGlassmorphism provides cardGlassmorphism,
        LocalLumioPureBlackOled provides pureBlackOled,
        LocalLumioHasCustomBackdrop provides hasCustomBackdrop,
        LocalLumioTimeDisplayMode provides timeDisplayMode,
        LocalLumioScrubberStyle provides scrubberStyle,
        LocalLumioShowTechnicalBadges provides showTechnicalBadges,
        LocalAdaptiveTokens provides adaptiveTokens,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumioTypography,
            shapes = LumioShapes,
            content = content,
        )
    }
}

object LumioTheme {
    val colors: LumioColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioColors.current

    val folderColor: Color?
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioFolderColor.current

    val cardGlassmorphism: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioCardGlassmorphism.current

    val pureBlackOled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioPureBlackOled.current

    val hasCustomBackdrop: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioHasCustomBackdrop.current

    val timeDisplayMode: TimeDisplayMode
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioTimeDisplayMode.current

    val scrubberStyle: ScrubberStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioScrubberStyle.current

    val showTechnicalBadges: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioShowTechnicalBadges.current

    val miniPlayerPadding: androidx.compose.ui.unit.Dp
        @Composable
        @ReadOnlyComposable
        get() = LocalMiniPlayerPadding.current

    val adaptive: AdaptiveLayoutTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAdaptiveTokens.current

    val spacing: LumioSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioSpacing.current

    val typography: androidx.compose.material3.Typography
        @Composable
        @ReadOnlyComposable
        get() = androidx.compose.material3.MaterialTheme.typography

    val shapes: androidx.compose.material3.Shapes
        @Composable
        @ReadOnlyComposable
        get() = androidx.compose.material3.MaterialTheme.shapes

    val customShapes: LumioCustomShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioCustomShapes.current

    val customTypography: LumioCustomTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalLumioCustomTypography.current

    val motion: LumioMotion
        get() = LumioMotion
}
