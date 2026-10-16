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
import kotlin.random.Random

private data class MetallicParticle(
    val initialXRatio: Float,
    val initialYRatio: Float,
    val radius: Float,
    val speedY: Float,
    val baseAlpha: Float,
    val phaseOffset: Float,
    val shimmerSpeed: Int,
    val isSilver: Boolean,
)

/**
 * Super lightweight metallic particle background.
 * Optimized for low-end devices:
 * - Pre-allocated static particles (no GC allocations during draw)
 * - Single Canvas with hardware-accelerated drawCircle calls
 * - Only 28 particles with subtle vertical drift and shimmer
 */
@Composable
fun MetallicParticlesBackground(
    dominantColor: Color,
    modifier: Modifier = Modifier,
    particleCount: Int = 28,
) {
    val particles = remember(particleCount) {
        val rand = Random(42)
        List(particleCount) {
            MetallicParticle(
                initialXRatio = rand.nextFloat(),
                initialYRatio = rand.nextFloat(),
                radius = 1.0f + rand.nextFloat() * 1.8f,
                speedY = 0.08f + rand.nextFloat() * 0.12f,
                baseAlpha = 0.15f + rand.nextFloat() * 0.35f,
                phaseOffset = rand.nextFloat() * 6.28f,
                shimmerSpeed = 3000 + rand.nextInt(3500),
                isSilver = rand.nextFloat() > 0.4f,
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "particlesTransition")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particleDrift",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val goldColor = Color(0xFFFFDF9E)
        val silverColor = Color(0xFFE2E8F0)

        for (p in particles) {
            val curY = ((p.initialYRatio - time * p.speedY) % 1.0f + 1.0f) % 1.0f * h
            val curX = (p.initialXRatio * w)

            val shimmerPhase = (time * 18_000 / p.shimmerSpeed + p.phaseOffset)
            val alphaFactor = 0.5f + 0.5f * kotlin.math.sin(shimmerPhase).toFloat()
            val finalAlpha = (p.baseAlpha * alphaFactor).coerceIn(0.06f, 0.65f)

            val baseParticleColor = if (p.isSilver) silverColor else goldColor
            // Blend lightly with dominant color hue
            val particleColor = Color(
                red = (baseParticleColor.red * 0.8f + dominantColor.red * 0.2f).coerceIn(0f, 1f),
                green = (baseParticleColor.green * 0.8f + dominantColor.green * 0.2f).coerceIn(0f, 1f),
                blue = (baseParticleColor.blue * 0.8f + dominantColor.blue * 0.2f).coerceIn(0f, 1f),
                alpha = finalAlpha,
            )

            drawCircle(
                color = particleColor,
                radius = p.radius,
                center = Offset(curX, curY),
            )
        }
    }
}
