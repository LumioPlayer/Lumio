package org.lumio.core.designsystem.component.slider

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme

/**
 * Modern, thin, refined slider matching Lumio's cinematic design system.
 * Features a slender 3dp visual track and a proportionate thumb, while maintaining
 * a comfortable 44dp touch/drag target.
 * Used identically for both player progress and real-time volume controls.
 */
@Composable
fun LumioThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    smoothProgress: Boolean = false,
    trackHeight: Dp = 3.dp,
    thumbNormalRadius: Dp = 5.dp,
    thumbPressedRadius: Dp = 7.5.dp,
    activeTrackColor: Color = LumioTheme.colors.primary,
    inactiveTrackColor: Color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f),
    thumbColor: Color = LumioTheme.colors.primary,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val normalizedValue = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)

    val visualProgress = remember { Animatable(normalizedValue) }
    LaunchedEffect(normalizedValue, isDragging, smoothProgress) {
        if (isDragging || !smoothProgress) {
            visualProgress.snapTo(normalizedValue)
        } else {
            val delta = normalizedValue - visualProgress.value
            // If track rewound, or skipped (>5%), snap immediately without tween lag
            if (delta < 0f || delta > 0.05f) {
                visualProgress.snapTo(normalizedValue)
            } else {
                visualProgress.animateTo(
                    targetValue = normalizedValue,
                    animationSpec = tween(durationMillis = 250, easing = LinearEasing),
                )
            }
        }
    }

    val currentProgress = if (isDragging) dragProgress else if (smoothProgress) visualProgress.value.coerceIn(0f, 1f) else normalizedValue

    val animatedThumbRadius by animateDpAsState(
        targetValue = if (isDragging) thumbPressedRadius else thumbNormalRadius,
        animationSpec = LumioTheme.motion.springSnappyDp,
        label = "thumbRadius",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                        val startFrac = (down.position.x / widthPx).coerceIn(0f, 1f)
                        isDragging = true
                        dragProgress = startFrac
                        val initialVal = valueRange.start + (startFrac * rangeSpan)
                        onValueChange(initialVal)
                        down.consume()

                        val currentPointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == currentPointerId }
                            if (change == null || change.changedToUpIgnoreConsumed() || !change.pressed) {
                                change?.consume()
                                isDragging = false
                                onValueChangeFinished?.invoke()
                                break
                            }
                            val currentFrac = (change.position.x / widthPx).coerceIn(0f, 1f)
                            dragProgress = currentFrac
                            val updatedVal = valueRange.start + (currentFrac * rangeSpan)
                            onValueChange(updatedVal)
                            change.consume()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(44.dp)) {
            val width = size.width
            val height = size.height
            val trackH = trackHeight.toPx()
            val thumbR = thumbPressedRadius.toPx() // Keep geometry consistent even when thumb radius animates
            val visualThumbR = animatedThumbRadius.toPx()
            val cy = height / 2f

            val cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)

            // 1. Inactive Track (Full width)
            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(0f, cy - (trackH / 2f)),
                size = Size(width, trackH),
                cornerRadius = cornerRadius,
            )

            // 2. Thumb center: traverses smoothly from thumbR to (width - thumbR)
            val availableWidth = (width - 2f * thumbR).coerceAtLeast(1f)
            val thumbCx = (thumbR + availableWidth * currentProgress).coerceIn(thumbR, width - thumbR)

            // 3. Active Track: extends to cover up to the center of the thumb
            val activeWidth = if (currentProgress >= 0.999f) width else thumbCx
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = activeTrackColor,
                    topLeft = Offset(0f, cy - (trackH / 2f)),
                    size = Size(activeWidth, trackH),
                    cornerRadius = cornerRadius,
                )
            }

            // 4. Thumb Glow (when dragging)
            if (isDragging) {
                drawCircle(
                    color = activeTrackColor.copy(alpha = 0.25f),
                    radius = visualThumbR * 1.8f,
                    center = Offset(thumbCx, cy),
                )
            }

            // 5. Thumb Body
            drawCircle(
                color = thumbColor,
                radius = visualThumbR,
                center = Offset(thumbCx, cy),
            )

            // 6. Crisp inner white core for premium contrast
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = visualThumbR * 0.35f,
                center = Offset(thumbCx, cy),
            )
        }
    }
}
