package org.lumio.core.designsystem.component.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Animated Play/Pause icon with spring-driven morphing between Play (▶) and Pause (❚❚).
 * Avoids abrupt icon replacement by coordinating fluid scale, fade, and spring settle.
 */
@Composable
fun PlayPauseMorphIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    iconSize: Dp = 32.dp,
    contentDescription: String? = null,
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (scaleIn(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 280f,
                ),
                initialScale = 0.75f,
            ) + fadeIn(animationSpec = tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)))
                .togetherWith(
                    scaleOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 300f,
                        ),
                        targetScale = 0.75f,
                    ) + fadeOut(animationSpec = tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
                )
        },
        label = "PlayPauseMorph",
        modifier = modifier,
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = contentDescription ?: if (playing) "Pause" else "Play",
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
