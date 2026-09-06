package org.lumio.core.designsystem.component.slider

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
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
    val currentProgress = if (isDragging) dragProgress else normalizedValue

    val animatedThumbRadius by animateDpAsState(
        targetValue = if (isDragging) thumbPressedRadius else thumbNormalRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "thumbRadius",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = { offset ->
                        isDragging = true
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        dragProgress = frac
                        val newValue = valueRange.start + (frac * rangeSpan)
                        onValueChange(newValue)
                        val success = tryAwaitRelease()
                        isDragging = false
                        if (success) {
                            onValueChangeFinished?.invoke()
                        }
                    },
                )
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        dragProgress = frac
                        val newValue = valueRange.start + (frac * rangeSpan)
                        onValueChange(newValue)
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        dragProgress = frac
                        val newValue = valueRange.start + (frac * rangeSpan)
                        onValueChange(newValue)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(44.dp)) {
            val width = size.width
            val height = size.height
            val trackH = trackHeight.toPx()
            val thumbR = animatedThumbRadius.toPx()
            val cy = height / 2f

            val cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)

            // 1. Inactive Track (Full width)
            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(0f, cy - (trackH / 2f)),
                size = Size(width, trackH),
                cornerRadius = cornerRadius,
            )

            // 2. Active Track
            val activeWidth = (width * currentProgress).coerceIn(0f, width)
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = activeTrackColor,
                    topLeft = Offset(0f, cy - (trackH / 2f)),
                    size = Size(activeWidth, trackH),
                    cornerRadius = cornerRadius,
                )
            }

            // 3. Thumb
            val thumbCx = activeWidth.coerceIn(thumbR, width - thumbR)
            if (isDragging) {
                // Subtle glow ring when dragging
                drawCircle(
                    color = activeTrackColor.copy(alpha = 0.25f),
                    radius = thumbR * 1.8f,
                    center = Offset(thumbCx, cy),
                )
            }
            drawCircle(
                color = thumbColor,
                radius = thumbR,
                center = Offset(thumbCx, cy),
            )
            // Tiny crisp inner white core for premium contrast
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = thumbR * 0.35f,
                center = Offset(thumbCx, cy),
            )
        }
    }
}
