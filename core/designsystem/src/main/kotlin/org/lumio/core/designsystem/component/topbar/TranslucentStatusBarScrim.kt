package org.lumio.core.designsystem.component.topbar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun TranslucentStatusBarScrim(
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val targetColor = if (isScrolled) {
        LumioTheme.colors.background.copy(alpha = 0.88f)
    } else {
        Color.Transparent
    }
    val animatedBgColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 200),
        label = "statusBarScrimColor",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(statusBarHeight)
            .background(animatedBgColor),
    )
}
