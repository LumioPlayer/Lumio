package org.lumio.core.designsystem.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Lumio Motion & Animation Design Engine.
 * Standardizes durations, spring physics curves, interactive touch responses, and navigation transitions.
 */
object LumioMotion {
    // Standard Durations (ms)
    const val DurationQuick: Int = 160
    const val DurationStandard: Int = 280
    const val DurationEmphasized: Int = 400
    const val DurationLong: Int = 600

    // Tactile Press Scale Constants
    const val CardPressScale: Float = 0.975f
    const val ItemPressScale: Float = 0.985f
    const val ButtonPressScale: Float = 0.96f

    // Standard Easing Curves
    val EmphasizedEnter: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedExit: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val SmoothDecelerate: Easing = LinearOutSlowInEasing
    val SmoothStandard: Easing = FastOutSlowInEasing

    // Spring Presets
    fun <T> springPress(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(
            stiffness = 1200f,
            dampingRatio = 0.90f,
            visibilityThreshold = visibilityThreshold,
        )

    fun <T> springTactile(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(
            stiffness = 450f,
            dampingRatio = 0.85f,
            visibilityThreshold = visibilityThreshold,
        )

    fun <T> springBouncy(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(
            stiffness = 300f,
            dampingRatio = 0.80f,
            visibilityThreshold = visibilityThreshold,
        )

    // Navigation transitions (Layered push with subtle parallax and quick fade exit to prevent bleed)
    fun screenEnter(): EnterTransition =
        slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(DurationStandard, easing = SmoothStandard),
        )

    fun screenExit(): ExitTransition =
        slideOutHorizontally(
            targetOffsetX = { -(it * 0.20f).toInt() },
            animationSpec = tween(DurationStandard, easing = SmoothStandard),
        ) + fadeOut(
            animationSpec = tween(120, easing = LinearEasing),
        )

    fun screenPopEnter(): EnterTransition =
        slideInHorizontally(
            initialOffsetX = { -(it * 0.20f).toInt() },
            animationSpec = tween(DurationStandard, easing = SmoothStandard),
        ) + fadeIn(
            animationSpec = tween(240, easing = SmoothStandard),
        )

    fun screenPopExit(): ExitTransition =
        slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(DurationStandard, easing = SmoothStandard),
        ) + fadeOut(
            animationSpec = tween(180, easing = LinearEasing),
        )

    // ViewMode Morph Spec (Grid <-> List <-> Detailed)
    val viewModeTransitionSpec: ContentTransform =
        (fadeIn(animationSpec = tween(DurationQuick, easing = SmoothDecelerate)) +
            scaleIn(initialScale = 0.97f, animationSpec = tween(DurationQuick, easing = EmphasizedEnter)))
            .togetherWith(
                fadeOut(animationSpec = tween((DurationQuick * 0.6f).toInt(), easing = SmoothStandard)) +
                    scaleOut(targetScale = 1.02f, animationSpec = tween((DurationQuick * 0.6f).toInt(), easing = SmoothStandard))
            )

    // Directional Sub-Tab Transition Spec
    fun subTabTransitionSpec(forward: Boolean): ContentTransform =
        if (forward) {
            (slideInHorizontally(
                initialOffsetX = { (it * 0.15f).toInt() },
                animationSpec = tween(DurationQuick, easing = EmphasizedEnter),
            ) + fadeIn(tween(DurationQuick)))
                .togetherWith(
                    slideOutHorizontally(
                        targetOffsetX = { -(it * 0.15f).toInt() },
                        animationSpec = tween(DurationQuick, easing = EmphasizedExit),
                    ) + fadeOut(tween((DurationQuick * 0.7f).toInt()))
                )
        } else {
            (slideInHorizontally(
                initialOffsetX = { -(it * 0.15f).toInt() },
                animationSpec = tween(DurationQuick, easing = EmphasizedEnter),
            ) + fadeIn(tween(DurationQuick)))
                .togetherWith(
                    slideOutHorizontally(
                        targetOffsetX = { (it * 0.15f).toInt() },
                        animationSpec = tween(DurationQuick, easing = EmphasizedExit),
                    ) + fadeOut(tween((DurationQuick * 0.7f).toInt()))
                )
        }
}

/**
 * Modifier that applies high-fidelity physical compression feedback on press.
 * Runs as a standard composable modifier with draw-phase layer transforms,
 * avoiding non-skippable ComposedModifier wrapper overhead.
 */
@Composable
fun Modifier.tactilePressEffect(
    interactionSource: InteractionSource,
    pressedScale: Float = LumioMotion.CardPressScale,
    label: String = "tactilePressScale",
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            scale.animateTo(pressedScale, LumioMotion.springPress())
        } else if (scale.value != 1f) {
            scale.animateTo(1f, LumioMotion.springPress())
        }
    }

    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
