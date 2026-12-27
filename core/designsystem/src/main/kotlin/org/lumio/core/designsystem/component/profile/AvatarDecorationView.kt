package org.lumio.core.designsystem.component.profile

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AvatarFramePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val previewColors: List<Color>,
)

object AvatarFrames {
    val NONE = AvatarFramePreset("none", "Default", "Clean borderless silhouette", listOf(Color.Gray))
    val NEON = AvatarFramePreset("neon", "Neon Cyber", "Rotating dual-tone electric glow", listOf(Color(0xFF00F5FF), Color(0xFFFF007F)))
    val AURORA = AvatarFramePreset("aurora", "Cosmic Aurora", "Undulating emerald & violet aura", listOf(Color(0xFF00FFA3), Color(0xFF7928CA)))
    val EQUALIZER = AvatarFramePreset("equalizer", "Retro Equalizer", "Pulsing audio visualizer wave", listOf(Color(0xFFFF5252), Color(0xFFFFEB3B), Color(0xFF2196F3)))
    val GOLD = AvatarFramePreset("gold", "Golden Radiance", "Specular metallic luxury shimmer", listOf(Color(0xFFFFD700), Color(0xFFFFA000)))
    val FROST = AvatarFramePreset("frost", "Frosted Minimal", "Translucent glass specular halo", listOf(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.2f)))

    val ALL = listOf(NONE, NEON, AURORA, EQUALIZER, GOLD, FROST)

    fun getPreset(id: String): AvatarFramePreset {
        return ALL.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

/**
 * Renders an animated Discord-style avatar decoration frame around the avatar content.
 * Built with native Compose shaders and Canvas transforms without external video/gif overhead.
 */
@Composable
fun AvatarFrameDecoration(
    frameId: String,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (frameId.isBlank() || frameId.equals("none", ignoreCase = true)) {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            content()
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "avatarFrameAnim")

    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "frameRotation",
    )

    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "framePulse",
    )

    val framePadding = 7.dp
    val totalSize = size + (framePadding * 2)

    Box(
        modifier = modifier
            .size(totalSize)
            .drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val avatarRadius = (size.toPx() / 2f)
                val strokeWidth = 3.5.dp.toPx()
                val ringRadius = avatarRadius + (strokeWidth / 2f) + 1.5.dp.toPx()

                onDrawBehind {
                    when (frameId.lowercase()) {
                        "neon" -> {
                            // Outer ambient halo
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF00F5FF).copy(alpha = 0.22f * pulse),
                                        Color(0xFFFF007F).copy(alpha = 0.12f * pulse),
                                        Color.Transparent,
                                    ),
                                    center = center,
                                    radius = ringRadius + 9.dp.toPx(),
                                ),
                                radius = ringRadius + 9.dp.toPx(),
                                center = center,
                            )

                            // Rotating neon sweep ring
                            rotate(degrees = rotation, pivot = center) {
                                val neonBrush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFF00F5FF),
                                        Color(0xFF7928CA),
                                        Color(0xFFFF007F),
                                        Color(0xFF00F5FF),
                                    ),
                                    center = center,
                                )
                                drawCircle(
                                    brush = neonBrush,
                                    radius = ringRadius,
                                    center = center,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                            }
                        }

                        "aurora" -> {
                            // Breathing Cosmic Aurora with soft floating aura
                            val dynamicAlpha = 0.5f + (0.5f * pulse)
                            rotate(degrees = -rotation * 0.6f, pivot = center) {
                                val auroraBrush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFF00FFA3).copy(alpha = dynamicAlpha),
                                        Color(0xFF0070F3).copy(alpha = dynamicAlpha),
                                        Color(0xFF7928CA).copy(alpha = dynamicAlpha),
                                        Color(0xFF00FFA3).copy(alpha = dynamicAlpha),
                                    ),
                                    center = center,
                                )
                                drawCircle(
                                    brush = auroraBrush,
                                    radius = ringRadius + (2.dp.toPx() * pulse),
                                    center = center,
                                    style = Stroke(width = strokeWidth * 0.9f, cap = StrokeCap.Round),
                                )
                            }
                        }

                        "equalizer" -> {
                            // Retro Synthwave visualizer ring
                            rotate(degrees = rotation * 0.8f, pivot = center) {
                                val eqBrush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFFFF3366),
                                        Color(0xFFFF9900),
                                        Color(0xFF33CCFF),
                                        Color(0xFFFF3366),
                                    ),
                                    center = center,
                                )
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), phase = rotation * 2f)
                                drawCircle(
                                    brush = eqBrush,
                                    radius = ringRadius,
                                    center = center,
                                    style = Stroke(width = strokeWidth * 1.1f, pathEffect = dashEffect),
                                )
                            }
                        }

                        "gold" -> {
                            // Imperial Golden Radiance with specular traveling highlight
                            rotate(degrees = rotation * 1.2f, pivot = center) {
                                val goldBrush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFFFFD700),
                                        Color(0xFFFFF9C4),
                                        Color(0xFFFFA000),
                                        Color(0xFFFFD700),
                                    ),
                                    center = center,
                                )
                                drawCircle(
                                    brush = goldBrush,
                                    radius = ringRadius,
                                    center = center,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                            }
                        }

                        "frost" -> {
                            // Frosted glass minimalist ring with subtle specular glint
                            val frostBrush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.20f),
                                    Color.White.copy(alpha = 0.70f),
                                    Color.White.copy(alpha = 0.85f),
                                ),
                                center = center,
                            )
                            rotate(degrees = rotation * 0.4f, pivot = center) {
                                drawCircle(
                                    brush = frostBrush,
                                    radius = ringRadius,
                                    center = center,
                                    style = Stroke(width = strokeWidth * 0.75f, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
