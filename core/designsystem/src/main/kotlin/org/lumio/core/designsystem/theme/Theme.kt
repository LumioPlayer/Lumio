package org.lumio.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode {
    System,
    Light,
    Dark,
    Black,
    Amber,
}

private val AmberColorScheme = darkColorScheme(
    primary = LumioAmberOrange,
    onPrimary = Color(0xFF381E00),
    primaryContainer = LumioAmberContainer,
    onPrimaryContainer = LumioOnAmberContainer,
    secondary = LumioAmberOrangeLight,
    onSecondary = Color(0xFF452B00),
    secondaryContainer = Color(0xFF4A3419),
    tertiary = Color(0xFFFFCC80),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF5E3400),
    background = LumioAmberBackground,
    onBackground = LumioAmberOnSurface,
    surface = LumioAmberSurface,
    onSurface = LumioAmberOnSurface,
    surfaceVariant = LumioAmberSurfaceContainerHighest,
    onSurfaceVariant = LumioAmberOnSurfaceVariant,
    outline = LumioAmberOutline,
    outlineVariant = LumioAmberOutlineVariant,
    error = LumioError,
    onError = LumioOnError,
    errorContainer = LumioErrorContainer,
    onErrorContainer = LumioOnErrorContainer,
)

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
    outline = LumioOutline,
    outlineVariant = LumioOutlineVariant,
    error = LumioError,
    onError = LumioOnError,
    errorContainer = LumioErrorContainer,
    onErrorContainer = LumioOnErrorContainer,
)

private val BlackColorScheme = darkColorScheme(
    primary = LumioBlackPrimary,
    onPrimary = LumioBlackOnPrimary,
    primaryContainer = LumioBlackPrimaryContainer,
    onPrimaryContainer = LumioBlackOnPrimaryContainer,
    secondary = LumioBlackSecondary,
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF181818),
    tertiary = LumioBlackTertiary,
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF222222),
    background = LumioBlackBackground,
    onBackground = LumioBlackOnSurface,
    surface = LumioBlackSurface,
    onSurface = LumioBlackOnSurface,
    surfaceVariant = LumioBlackSurfaceContainerHigh,
    onSurfaceVariant = LumioBlackOnSurfaceVariant,
    outline = LumioBlackOutline,
    outlineVariant = LumioBlackOutlineVariant,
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
    outline = LumioLightOutline,
    outlineVariant = LumioLightOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

@Composable
fun LumioTheme(
    themeMode: ThemeMode = ThemeMode.Black,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Black, ThemeMode.Amber -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        themeMode == ThemeMode.Black -> BlackColorScheme
        themeMode == ThemeMode.Amber -> AmberColorScheme
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val isDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val basePalette = when (themeMode) {
        ThemeMode.Black -> LumioBlackColorPalette
        ThemeMode.Amber -> LumioAmberColorPalette
        ThemeMode.Light -> LumioLightColorPalette
        ThemeMode.Dark -> LumioDarkColorPalette
        ThemeMode.System -> if (isDark) LumioDarkColorPalette else LumioLightColorPalette
    }

    val lumioPalette = if (isDynamic) {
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
    } else {
        basePalette
    }

    val spacing = LumioSpacing()
    val customShapes = LumioCustomShapes()
    val customTypography = LumioCustomTypography()

    CompositionLocalProvider(
        LocalLumioColors provides lumioPalette,
        LocalLumioSpacing provides spacing,
        LocalLumioCustomShapes provides customShapes,
        LocalLumioCustomTypography provides customTypography,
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
}
