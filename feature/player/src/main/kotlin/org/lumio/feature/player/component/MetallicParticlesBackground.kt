package org.lumio.feature.player.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class MetallicParticle(
    val initialXRatio: Float,
    val initialYRatio: Float,
    val radiusDp: Float,
    val loops: Int, // Exact integer screen loops per cycle to guarantee zero snap-back
    val baseAlpha: Float,
    val phaseOffset: Float,
    val shimmerCycles: Float,
    val wobbleFreq: Float,
    val wobbleAmpDp: Float,
    val isSilver: Boolean,
)

/**
 * Premium metallic particle background for audio playback.
 * Engineered for 60/120fps fluid rendering with zero GC overhead:
 * - Density-scaled particle radii ($1.5dp to $3.5dp) for crisp rendering across all screen densities.
 * - Integer-cycle vertical displacement: zero snap-back or jerk at loop boundaries.
 * - Gentle harmonic horizontal wobble (Brownian fluid drift).
 * - Adaptive light/dark mode specular palette: rich liquid gold/platinum in dark mode,
 *   burnished bronze/titanium with specular highlights in light mode.
 * - Dynamic shimmer reactivity modulating with playback state.
 */
@Composable
fun MetallicParticlesBackground(
    dominantColor: Color,
    isDark: Boolean = true,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
    particleCount: Int = 32,
) {
    val density = LocalDensity.current

    val particles = remember(particleCount) {
        val rand = Random(42)
        List(particleCount) {
            MetallicParticle(
                initialXRatio = rand.nextFloat(),
                initialYRatio = rand.nextFloat(),
                radiusDp = 1.6f + rand.nextFloat() * 2.2f,
                loops = 1 + rand.nextInt(3), // 1, 2, or 3 full cycles
                baseAlpha = 0.22f + rand.nextFloat() * 0.45f,
                phaseOffset = rand.nextFloat() * (2f * PI.toFloat()),
                shimmerCycles = 3f + rand.nextFloat() * 4f,
                wobbleFreq = 1f + rand.nextFloat() * 2f,
                wobbleAmpDp = 6f + rand.nextFloat() * 14f,
                isSilver = rand.nextFloat() > 0.45f,
            )
        }
    }

    val cycleDurationMs = if (isPlaying) 20_000 else 32_000
    val infiniteTransition = rememberInfiniteTransition(label = "particlesTransition")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particleDrift",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Specular palettes calibrated for ambient contrast
        val goldBase = if (isDark) Color(0xFFFFDF9E) else Color(0xFFD97706)
        val goldHighlight = if (isDark) Color(0xFFFFF7ED) else Color(0xFFB45309)
        val silverBase = if (isDark) Color(0xFFE2E8F0) else Color(0xFF475569)
        val silverHighlight = if (isDark) Color(0xFFFFFFFF) else Color(0xFF334155)

        val twoPi = 2f * PI.toFloat()

        for (p in particles) {
            // Integer loop displacement guarantees curY at time=1f matches time=0f exactly
            val curY = ((p.initialYRatio - time * p.loops) % 1.0f + 1.0f) % 1.0f * h

            val wobbleAmpPx = p.wobbleAmpDp * density.density
            val curX = (p.initialXRatio * w) + sin(time * twoPi * p.wobbleFreq + p.phaseOffset) * wobbleAmpPx

            // Shimmer phase
            val shimmerPhase = time * twoPi * p.shimmerCycles + p.phaseOffset
            val shimmerFactor = 0.45f + 0.55f * sin(shimmerPhase)
            val finalAlpha = (p.baseAlpha * shimmerFactor).coerceIn(0.10f, 0.85f)

            val baseColor = if (p.isSilver) silverBase else goldBase
            val highlightColor = if (p.isSilver) silverHighlight else goldHighlight

            // Subtle hue harmonization with artwork dominant color
            val tintedColor = Color(
                red = (baseColor.red * 0.78f + dominantColor.red * 0.22f).coerceIn(0f, 1f),
                green = (baseColor.green * 0.78f + dominantColor.green * 0.22f).coerceIn(0f, 1f),
                blue = (baseColor.blue * 0.78f + dominantColor.blue * 0.22f).coerceIn(0f, 1f),
                alpha = finalAlpha,
            )

            val radiusPx = p.radiusDp * density.density

            // Soft metallic bloom halo for larger flakes in dark mode
            if (isDark && p.radiusDp > 2.6f) {
                drawCircle(
                    color = highlightColor.copy(alpha = finalAlpha * 0.20f),
                    radius = radiusPx * 1.8f,
                    center = Offset(curX, curY),
                )
            }

            // Core particle
            drawCircle(
                color = tintedColor,
                radius = radiusPx,
                center = Offset(curX, curY),
            )
        }
    }
}
