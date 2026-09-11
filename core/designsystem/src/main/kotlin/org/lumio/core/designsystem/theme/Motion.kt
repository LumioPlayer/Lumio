package org.lumio.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Canonical motion tokens for Lumio adhering to DESIGN.md Section 35.
 *
 * Timings:
 * - fast: 120ms (micro-interactions, icon state morphs, toggles)
 * - normal: 200ms (bottom sheets, tab switches, cards, HUD overlays)
 * - slow: 300ms (full screen player transitions, dialogs)
 *
 * Curves:
 * - Standard, decelerate, and accelerate curves without cartoonish bouncing.
 */
@Immutable
data class LumioMotion(
    val durationFast: Int = 120,
    val durationNormal: Int = 200,
    val durationSlow: Int = 300,
    val durationScreenEnter: Int = 400,
    val durationScreenExit: Int = 360,
    val durationScreen: Int = 380,

    val easingStandard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f),
    val easingDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f),
    val easingAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f),
    val easingFastOutSlow: Easing = FastOutSlowInEasing,
    val easingLinearOutSlow: Easing = LinearOutSlowInEasing,

    val curveStandard: Easing = easingStandard,
    val curveDecelerate: Easing = easingDecelerate,
    val curveAccelerate: Easing = easingAccelerate,

    val springSnappy: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    ),
    val springSnappyDp: SpringSpec<androidx.compose.ui.unit.Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    ),
    val springGentle: SpringSpec<Float> = spring(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessLow,
    ),
)

val LocalLumioMotion = staticCompositionLocalOf { LumioMotion() }
