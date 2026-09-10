package org.lumio.core.designsystem.component.logo

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioAmber
import org.lumio.core.designsystem.theme.LumioTheme

/**
 * Lumio Brand Logo: Minimalist geometric fox silhouette enveloping a play triangle.
 * Based on the Lumio brand specification and logo design.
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
        Canvas(modifier = Modifier.size(size)) {
            drawLumioFox(
                primaryColor = if (isMonochrome) primaryColor else accentColor,
                triangleColor = if (isMonochrome) primaryColor else accentColor,
            )
        }
    }
}

/**
 * Lumio Brand Header containing Fox icon + "Lumio" logotype.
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

private fun DrawScope.drawLumioFox(
    primaryColor: Color,
    triangleColor: Color,
) {
    val w = size.width
    val h = size.height

    // 1. Geometric Fox Head & Body Arc
    val foxPath = Path().apply {
        // Start at top ear tip
        moveTo(w * 0.46f, h * 0.08f)
        // Back of ear down to head
        lineTo(w * 0.36f, h * 0.22f)
        // Forehead down into arched back
        cubicTo(
            w * 0.16f, h * 0.36f,
            w * 0.10f, h * 0.58f,
            w * 0.28f, h * 0.82f,
        )
        // Tail/body arc bottom curve tapering inward
        cubicTo(
            w * 0.38f, h * 0.94f,
            w * 0.44f, h * 0.94f,
            w * 0.48f, h * 0.86f,
        )
        // Inside arc tracing upward around the play triangle
        cubicTo(
            w * 0.28f, h * 0.68f,
            w * 0.32f, h * 0.44f,
            w * 0.58f, h * 0.38f,
        )
        // Snout top ridge extending rightward
        lineTo(w * 0.88f, h * 0.48f)
        // Tip of snout
        cubicTo(
            w * 0.94f, h * 0.50f,
            w * 0.94f, h * 0.54f,
            w * 0.86f, h * 0.56f,
        )
        // Jaw / cheek returning back
        cubicTo(
            w * 0.72f, h * 0.60f,
            w * 0.60f, h * 0.52f,
            w * 0.52f, h * 0.42f,
        )
        // Front ear ridge up to ear tip
        lineTo(w * 0.46f, h * 0.08f)
        close()
    }

    drawPath(path = foxPath, color = primaryColor)

    // 2. Play Triangle nestled in the belly of the fox
    val playTriangle = Path().apply {
        moveTo(w * 0.42f, h * 0.54f)
        lineTo(w * 0.42f, h * 0.82f)
        lineTo(w * 0.72f, h * 0.68f)
        close()
    }

    drawPath(path = playTriangle, color = triangleColor)
}
