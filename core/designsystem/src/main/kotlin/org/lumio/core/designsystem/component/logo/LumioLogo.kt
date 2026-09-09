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
import org.lumio.core.designsystem.theme.LumioAmber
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
    accentColor: Color = LumioAmber,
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
    val darkDetails = Color(0xFF0F141C)

    // 1. Cute Monster Horns (Top)
    val leftHorn = Path().apply {
        moveTo(w * 0.22f, h * 0.22f)
        cubicTo(
            w * 0.19f, h * 0.14f,
            w * 0.20f, h * 0.05f,
            w * 0.28f, h * 0.04f,
        )
        cubicTo(
            w * 0.34f, h * 0.04f,
            w * 0.36f, h * 0.12f,
            w * 0.37f, h * 0.22f,
        )
        close()
    }
    drawPath(path = leftHorn, color = if (isMonochrome) primaryColor else accentColor)

    val rightHorn = Path().apply {
        moveTo(w * 0.63f, h * 0.22f)
        cubicTo(
            w * 0.64f, h * 0.12f,
            w * 0.66f, h * 0.04f,
            w * 0.72f, h * 0.04f,
        )
        cubicTo(
            w * 0.80f, h * 0.05f,
            w * 0.81f, h * 0.14f,
            w * 0.78f, h * 0.22f,
        )
        close()
    }
    drawPath(path = rightHorn, color = if (isMonochrome) primaryColor else accentColor)

    // 2. Cassette Outer Cartridge Body (Rounded Squircle)
    val bodyTop = h * 0.20f
    val bodyHeight = h * 0.72f
    val bodyLeft = w * 0.08f
    val bodyWidth = w * 0.84f
    val bodyCornerRadius = w * 0.14f

    drawRoundRect(
        color = primaryColor,
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyWidth, bodyHeight),
        cornerRadius = CornerRadius(bodyCornerRadius, bodyCornerRadius),
    )

    // 3. Four Corner Screws
    val screwRadius = w * 0.022f
    drawCircle(color = darkDetails.copy(alpha = 0.5f), radius = screwRadius, center = Offset(w * 0.15f, h * 0.27f))
    drawCircle(color = darkDetails.copy(alpha = 0.5f), radius = screwRadius, center = Offset(w * 0.85f, h * 0.27f))
    drawCircle(color = darkDetails.copy(alpha = 0.5f), radius = screwRadius, center = Offset(w * 0.15f, h * 0.85f))
    drawCircle(color = darkDetails.copy(alpha = 0.5f), radius = screwRadius, center = Offset(w * 0.85f, h * 0.85f))

    // 4. Cassette Label / Face Panel
    val faceLeft = w * 0.14f
    val faceTop = h * 0.26f
    val faceWidth = w * 0.72f
    val faceHeight = h * 0.44f
    val faceCorner = w * 0.08f
    val faceColor = if (isMonochrome) {
        primaryColor.copy(alpha = 0.25f)
    } else {
        accentColor
    }

    drawRoundRect(
        color = faceColor,
        topLeft = Offset(faceLeft, faceTop),
        size = Size(faceWidth, faceHeight),
        cornerRadius = CornerRadius(faceCorner, faceCorner),
    )

    // 5. Tape Window / Visor
    val visorLeft = w * 0.22f
    val visorTop = h * 0.36f
    val visorWidth = w * 0.56f
    val visorHeight = h * 0.22f
    val visorCorner = visorHeight / 2f

    drawRoundRect(
        color = darkDetails,
        topLeft = Offset(visorLeft, visorTop),
        size = Size(visorWidth, visorHeight),
        cornerRadius = CornerRadius(visorCorner, visorCorner),
    )

    // Bridge / tape segment in the middle between spools
    drawRoundRect(
        color = primaryColor.copy(alpha = 0.4f),
        topLeft = Offset(w * 0.46f, h * 0.41f),
        size = Size(w * 0.08f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
    )

    // 6. Cute Spool Monster Eyes
    val eyeRadius = w * 0.09f
    val leftCenter = Offset(w * 0.34f, h * 0.47f)
    val rightCenter = Offset(w * 0.66f, h * 0.47f)

    drawEye(
        center = leftCenter,
        radius = eyeRadius,
        accentColor = if (isMonochrome) primaryColor else accentColor,
        darkColor = darkDetails,
    )

    drawEye(
        center = rightCenter,
        radius = eyeRadius,
        accentColor = if (isMonochrome) primaryColor else accentColor,
        darkColor = darkDetails,
    )

    // 7. Happy Smile with Tiny Monster Fang
    val smilePath = Path().apply {
        moveTo(w * 0.42f, h * 0.61f)
        quadraticTo(
            w * 0.50f, h * 0.665f,
            w * 0.58f, h * 0.61f,
        )
    }
    drawPath(
        path = smilePath,
        color = darkDetails,
        style = Stroke(
            width = w * 0.028f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )

    // Tiny Fang
    val fangPath = Path().apply {
        moveTo(w * 0.48f, h * 0.635f)
        lineTo(w * 0.50f, h * 0.675f)
        lineTo(w * 0.52f, h * 0.635f)
        close()
    }
    drawPath(path = fangPath, color = Color.White)

    // 8. Bottom Cassette Head Area / Trapezoid
    val trapezoid = Path().apply {
        moveTo(w * 0.25f, h * 0.73f)
        lineTo(w * 0.75f, h * 0.73f)
        lineTo(w * 0.81f, h * 0.88f)
        lineTo(w * 0.19f, h * 0.88f)
        close()
    }
    drawPath(
        path = trapezoid,
        color = primaryColor.copy(alpha = 0.18f),
    )
    drawPath(
        path = trapezoid,
        color = darkDetails.copy(alpha = 0.35f),
        style = Stroke(width = w * 0.015f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Media Play Triangle ▶ inside the bottom trapezoid
    val playTriangle = Path().apply {
        moveTo(w * 0.47f, h * 0.775f)
        lineTo(w * 0.47f, h * 0.835f)
        lineTo(w * 0.54f, h * 0.805f)
        close()
    }
    drawPath(path = playTriangle, color = darkDetails)

    // Left and right tape guide holes
    val holeRadius = w * 0.024f
    drawCircle(color = darkDetails, radius = holeRadius, center = Offset(w * 0.32f, h * 0.805f))
    drawCircle(color = darkDetails, radius = holeRadius, center = Offset(w * 0.68f, h * 0.805f))
}

private fun DrawScope.drawEye(
    center: Offset,
    radius: Float,
    accentColor: Color,
    darkColor: Color,
) {
    // Outer spool wheel
    drawCircle(color = accentColor, radius = radius, center = center)

    // Spool wheel notches (teeth)
    val toothColor = darkColor.copy(alpha = 0.6f)
    for (i in 0 until 4) {
        val angle = i * 90f * (Math.PI / 180f).toFloat()
        val cos = kotlin.math.cos(angle)
        val sin = kotlin.math.sin(angle)
        val notchCenter = Offset(
            center.x + cos * (radius * 0.75f),
            center.y + sin * (radius * 0.75f),
        )
        drawCircle(color = toothColor, radius = radius * 0.22f, center = notchCenter)
    }

    // Deep pupil
    drawCircle(color = darkColor, radius = radius * 0.65f, center = center)

    // Cute Anime / Monster Sparkle Highlights
    val primarySparkleCenter = Offset(center.x + radius * 0.20f, center.y - radius * 0.20f)
    drawCircle(color = Color.White, radius = radius * 0.28f, center = primarySparkleCenter)

    val secondarySparkleCenter = Offset(center.x - radius * 0.24f, center.y + radius * 0.24f)
    drawCircle(color = Color.White, radius = radius * 0.14f, center = secondarySparkleCenter)
}
