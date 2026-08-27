package org.lumio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class LumioSpacing(
    val space2: Dp = 2.dp,
    val space4: Dp = 4.dp,
    val space8: Dp = 8.dp,
    val space12: Dp = 12.dp,
    val space16: Dp = 16.dp,
    val space20: Dp = 20.dp,
    val space24: Dp = 24.dp,
    val space32: Dp = 32.dp,
    val space40: Dp = 40.dp,
    val space48: Dp = 48.dp,
    val space64: Dp = 64.dp,
    val touchTargetMin: Dp = 48.dp,
    val marginMobile: Dp = 16.dp,
    val marginTablet: Dp = 24.dp,
    val gutter: Dp = 12.dp,
)

val LocalLumioSpacing = staticCompositionLocalOf {
    LumioSpacing()
}
