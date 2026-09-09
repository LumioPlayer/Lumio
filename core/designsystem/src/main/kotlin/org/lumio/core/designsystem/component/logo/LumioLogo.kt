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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioSlateDark
import org.lumio.core.designsystem.theme.LumioTheme

/**
 * Lumio Brand Logo: Minimalist flaticon mascot - the cute Cassette Monster.
 * Features a retro cassette tape cartridge body, playful monster horns,
 * expressive shining spool eyes, a happy smile with a tiny fang, and
 * a bottom media play triangle.
 */
@Composable
fun LumioLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    primaryColor: Color = LumioTheme.colors.primary,
    accentColor: Color = LumioSlateDark,
    isMonochrome: Boolean = false,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            drawLumioCassetteMonster(
                primaryColor = primaryColor,
                accentColor = if (isMonochrome) primaryColor else accentColor,
                isMonochrome = isMonochrome,
            )
        }
    }
}

/**
 * Lumio Brand Header containing cute Cassette Monster icon + "Lumio" logotype.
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

private fun DrawScope.drawLumioCassetteMonster(
    primaryColor: Color,
    accentColor: Color,
    isMonochrome: Boolean,
) {
    val w = size.width
    val h = size.height
    val hornColor = if (isMonochrome) primaryColor else accentColor

    // 1. Sleek Minimalist Monster Horns
    val leftHorn = Path().apply {
        moveTo(w * 0.30f, h * 0.38f)
        lineTo(w * 0.21f, h * 0.16f)
        cubicTo(w * 0.24f, h * 0.11f, w * 0.34f, h * 0.13f, w * 0.41f, h * 0.30f)
        close()
    }
    drawPath(path = leftHorn, color = hornColor)

    val rightHorn = Path().apply {
        moveTo(w * 0.70f, h * 0.38f)
        lineTo(w * 0.79f, h * 0.16f)
        cubicTo(w * 0.76f, h * 0.11f, w * 0.66f, h * 0.13f, w * 0.59f, h * 0.30f)
        close()
    }
    drawPath(path = rightHorn, color = hornColor)

    // 2. Bold Rounded Squircle Head / Cassette Body
    val bodyLeft = w * 0.14f
    val bodyTop = h * 0.28f
    val bodyWidth = w * 0.72f
    val bodyHeight = h * 0.60f
    val cornerRadius = w * 0.18f

    drawRoundRect(
        color = primaryColor,
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyWidth, bodyHeight),
        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
    )

    // 3. Two Bold Circular Monster Spool Eyes
    val eyeColor = Color(0xFF0E1217)
    val eyeRadius = w * 0.10f
    val eyeY = h * 0.52f
    val leftEyeCenter = Offset(w * 0.38f, eyeY)
    val rightEyeCenter = Offset(w * 0.62f, eyeY)

    drawCircle(color = eyeColor, radius = eyeRadius, center = leftEyeCenter)
    drawCircle(color = eyeColor, radius = eyeRadius, center = rightEyeCenter)

    // 4. Crisp White Eye Catchlights
    val catchlightRadius = eyeRadius * 0.36f
    drawCircle(
        color = Color.White,
        radius = catchlightRadius,
        center = Offset(leftEyeCenter.x + eyeRadius * 0.22f, leftEyeCenter.y - eyeRadius * 0.22f),
    )
    drawCircle(
        color = Color.White,
        radius = catchlightRadius,
        center = Offset(rightEyeCenter.x + eyeRadius * 0.22f, rightEyeCenter.y - eyeRadius * 0.22f),
    )

    // 5. Play Mark Smile / Media Symbol (Center)
    val playPath = Path().apply {
        val cx = w * 0.50f
        val cy = h * 0.71f
        val s = w * 0.065f
        moveTo(cx - s * 0.8f, cy - s)
        lineTo(cx + s * 1.1f, cy)
        lineTo(cx - s * 0.8f, cy + s)
        close()
    }
    drawPath(path = playPath, color = Color.White)
}
