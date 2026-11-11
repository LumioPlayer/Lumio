package org.lumio.core.designsystem.component.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.lumio.core.designsystem.theme.LumioTheme

/**
 * Standard screen container providing solid or semi-opaque backing.
 * Prevents transparency ghosting/bleed-through during NavHost horizontal slide transitions.
 */
@Composable
fun LumioScreen(
    modifier: Modifier = Modifier,
    hasCustomBackdrop: Boolean = LumioTheme.hasCustomBackdrop,
    content: @Composable BoxScope.() -> Unit,
) {
    val backgroundColor = if (hasCustomBackdrop) {
        LumioTheme.colors.background.copy(alpha = 0.94f)
    } else {
        LumioTheme.colors.background
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor),
        content = content,
    )
}
