package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adaptive layout tokens providing breakpoint awareness and dimension constraints
 * following Material 3 adaptive design guidelines.
 */
@Immutable
data class AdaptiveLayoutTokens(
    val isCompactWidth: Boolean = true,
    val isMediumWidth: Boolean = false,
    val isExpandedWidth: Boolean = false,
    val isCompactHeight: Boolean = false,
    val contentMaxWidth: Dp = Dp.Unspecified,
    val dialogMaxWidth: Dp = 520.dp,
    val navigationRailWidth: Dp = 80.dp,
)

val LocalAdaptiveTokens = staticCompositionLocalOf {
    AdaptiveLayoutTokens()
}

@Composable
fun rememberAdaptiveLayoutTokens(): AdaptiveLayoutTokens {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp

    return remember(widthDp, heightDp) {
        val isCompactWidth = widthDp < 600
        val isMediumWidth = widthDp in 600..839
        val isExpandedWidth = widthDp >= 840
        val isCompactHeight = heightDp < 480
        val contentMaxWidth = if (!isCompactWidth) 680.dp else Dp.Unspecified

        AdaptiveLayoutTokens(
            isCompactWidth = isCompactWidth,
            isMediumWidth = isMediumWidth,
            isExpandedWidth = isExpandedWidth,
            isCompactHeight = isCompactHeight,
            contentMaxWidth = contentMaxWidth,
            dialogMaxWidth = 520.dp,
            navigationRailWidth = 80.dp,
        )
    }
}
