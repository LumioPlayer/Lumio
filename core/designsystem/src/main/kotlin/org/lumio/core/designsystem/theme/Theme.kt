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
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode {
    System,
    Light,
    Dark,
    Black,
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
    outline = LumioOutline,
    outlineVariant = LumioOutlineVariant,
    error = LumioError,
    onError = LumioOnError,
    errorContainer = LumioErrorContainer,
    onErrorContainer = LumioOnErrorContainer,
)

private val BlackColorScheme = darkColorScheme(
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
    background = LumioTrueBlack,
    onBackground = LumioOnSurface,
    surface = LumioTrueBlack,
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

@Composable
fun LumioTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Black -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        themeMode == ThemeMode.Black -> BlackColorScheme
        else -> DarkColorScheme
    }

    val lumioPalette = if (themeMode == ThemeMode.Black) {
        LumioBlackColorPalette
    } else {
        LumioDarkColorPalette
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
