package org.lumio.core.designsystem.component.slider

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.lumio.core.designsystem.theme.LumioTheme

/**
 * Modern, thin, refined slider matching Lumio's cinematic design system.
 * Features a slender 3dp visual track and a proportionate thumb, while maintaining
 * a comfortable 44dp touch/drag target.
 * Supports tactile haptic scrubbing and visual A-B loop repeat markers.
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
    markerStartFraction: Float? = null,
    markerEndFraction: Float? = null,
    chapterFractions: List<Float> = emptyList(),
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var lastHapticProgress by remember { mutableFloatStateOf(0f) }
    var lastHapticChapterIndex by remember { mutableStateOf(-1) }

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

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (isDragging) (trackHeight * 1.8f).coerceAtLeast(5.5.dp) else trackHeight,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "trackHeight",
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
                            if (abs(currentFrac - lastHapticProgress) >= 0.04f) {
                                lastHapticProgress = currentFrac
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (chapterFractions.isNotEmpty()) {
                                val nearestChapter = chapterFractions.indexOfFirst { abs(it - currentFrac) < 0.012f }
                                if (nearestChapter != -1 && nearestChapter != lastHapticChapterIndex) {
                                    lastHapticChapterIndex = nearestChapter
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (nearestChapter == -1) {
                                    lastHapticChapterIndex = -1
                                }
                            }
                            val updatedVal = valueRange.start + (currentFrac * rangeSpan)
                            onValueChange(updatedVal)
                            change.consume()
                        }
                        lastHapticChapterIndex = -1
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(44.dp)) {
            val width = size.width
            val height = size.height
            val trackH = animatedTrackHeight.toPx()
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

            // 1.5. A-B Loop Region & Marker Pins
            val startFrac = markerStartFraction?.coerceIn(0f, 1f)
            val endFrac = markerEndFraction?.coerceIn(0f, 1f)
            if (startFrac != null && endFrac != null && endFrac > startFrac) {
                val left = width * startFrac
                val right = width * endFrac
                drawRoundRect(
                    color = activeTrackColor.copy(alpha = 0.45f),
                    topLeft = Offset(left, cy - (trackH * 1.5f)),
                    size = Size(right - left, trackH * 3f),
                    cornerRadius = CornerRadius(trackH, trackH),
                )
            }

            // Point A Pin (High-contrast Outline + Core)
            if (startFrac != null) {
                val pinAx = (width * startFrac).coerceIn(0f, width)
                drawLine(
                    color = Color.Black.copy(alpha = 0.85f),
                    start = Offset(pinAx, cy - 9.dp.toPx()),
                    end = Offset(pinAx, cy + 9.dp.toPx()),
                    strokeWidth = 3.5.dp.toPx(),
                )
                drawLine(
                    color = Color.White,
                    start = Offset(pinAx, cy - 8.dp.toPx()),
                    end = Offset(pinAx, cy + 8.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.85f),
                    radius = 4.5.dp.toPx(),
                    center = Offset(pinAx, cy - 8.dp.toPx()),
                )
                drawCircle(
                    color = activeTrackColor,
                    radius = 3.dp.toPx(),
                    center = Offset(pinAx, cy - 8.dp.toPx()),
                )
            }

            // Point B Pin (High-contrast Outline + Core)
            if (endFrac != null) {
                val pinBx = (width * endFrac).coerceIn(0f, width)
                drawLine(
                    color = Color.Black.copy(alpha = 0.85f),
                    start = Offset(pinBx, cy - 9.dp.toPx()),
                    end = Offset(pinBx, cy + 9.dp.toPx()),
                    strokeWidth = 3.5.dp.toPx(),
                )
                drawLine(
                    color = Color.White,
                    start = Offset(pinBx, cy - 8.dp.toPx()),
                    end = Offset(pinBx, cy + 8.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.85f),
                    radius = 4.5.dp.toPx(),
                    center = Offset(pinBx, cy + 8.dp.toPx()),
                )
                drawCircle(
                    color = activeTrackColor,
                    radius = 3.dp.toPx(),
                    center = Offset(pinBx, cy + 8.dp.toPx()),
                )
            }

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

            // 2.5. Chapter Dividers (Notches)
            for (frac in chapterFractions) {
                if (frac in 0.005f..0.995f) {
                    val chapterX = (width * frac).coerceIn(0f, width)
                    drawRect(
                        color = Color.Black.copy(alpha = 0.90f),
                        topLeft = Offset(chapterX - 1.dp.toPx(), cy - (trackH * 1.4f)),
                        size = Size(2.dp.toPx(), trackH * 2.8f),
                    )
                }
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
            // Crisp outer rim to ensure separation from active track and background in all themes
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = thumbR + 0.75f,
                center = Offset(thumbCx, cy),
            )
            drawCircle(
                color = thumbColor,
                radius = thumbR,
                center = Offset(thumbCx, cy),
            )
            // Adaptive inner core for premium contrast in both light and dark/AMOLED themes
            val isThumbLight = (0.299f * thumbColor.red + 0.587f * thumbColor.green + 0.114f * thumbColor.blue) > 0.5f
            val coreColor = if (isThumbLight) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.85f)
            drawCircle(
                color = coreColor,
                radius = thumbR * 0.32f,
                center = Offset(thumbCx, cy),
            )
        }
    }
}
