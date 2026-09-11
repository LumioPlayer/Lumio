package org.lumio.core.designsystem.component.logo

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.R
import org.lumio.core.designsystem.theme.LumioTheme

/**
 * Lumio Brand Logo: Official Lumio emblem loaded from logo.png asset.
 */
@Composable
fun LumioLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    primaryColor: Color = LumioTheme.colors.primary,
    accentColor: Color = LumioTheme.colors.primary,
    isMonochrome: Boolean = false,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_lumio_logo),
            contentDescription = "Lumio Logo",
            modifier = Modifier.size(size),
            contentScale = ContentScale.Fit,
            colorFilter = if (isMonochrome) ColorFilter.tint(primaryColor) else null,
        )
    }
}

/**
 * Lumio Brand Header containing logo icon + "Lumio" logotype.
 */
@Composable
fun LumioBrandHeader(
    modifier: Modifier = Modifier,
    logoSize: Dp = 26.dp,
    textColor: Color = LumioTheme.colors.onSurface,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LumioLogo(size = logoSize)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Lumio",
            style = LumioTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            color = textColor,
        )
    }
}
