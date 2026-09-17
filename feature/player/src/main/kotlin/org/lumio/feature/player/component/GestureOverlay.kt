package org.lumio.feature.player.component

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private enum class DragType {
    NONE,
    VERTICAL_BRIGHTNESS,
    VERTICAL_VOLUME,
    HORIZONTAL_SEEK,
}

@Composable
fun GestureOverlay(
    isLocked: Boolean,
    onSingleTap: () -> Unit,
    onDoubleTapSeek: (Duration) -> Unit,
    onBrightnessDrag: (delta: Float) -> Unit,
    onVolumeDrag: (delta: Float) -> Unit,
    onSeekDrag: (deltaMs: Long) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
    doubleTapSeekSeconds: Int = 10,
    volumeGestureEnabled: Boolean = true,
    brightnessGestureEnabled: Boolean = true,
    seekGestureEnabled: Boolean = true,
    onFastForwardStart: () -> Unit = {},
    onFastForwardEnd: () -> Unit = {},
    onPinchZoomIn: (() -> Unit)? = null,
    onPinchZoomOut: (() -> Unit)? = null,
    onTransform: ((zoomFactor: Float, panDelta: Offset) -> Unit)? = null,
    onTransformEnd: (() -> Unit)? = null,
    onTwoFingerDoubleTap: (() -> Unit)? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val edgeMarginPx = with(density) { 28.dp.toPx() }

    val anyDragEnabled = volumeGestureEnabled || brightnessGestureEnabled || seekGestureEnabled

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isLocked, anyDragEnabled, volumeGestureEnabled, brightnessGestureEnabled, seekGestureEnabled) {
                if (!isLocked && anyDragEnabled) {
                    var activeDragType = DragType.NONE
                    var initialTouchPos = Offset.Zero
                    var accumulatedSeekDeltaMs = 0L
                    var totalDragDistance = 0f

                    detectDragGestures(
                        onDragStart = { offset ->
                            initialTouchPos = offset
                            activeDragType = DragType.NONE
                            accumulatedSeekDeltaMs = 0L
                            totalDragDistance = 0f
                        },
                        onDragEnd = {
                            activeDragType = DragType.NONE
                            accumulatedSeekDeltaMs = 0L
                            onDragEnd()
                        },
                        onDragCancel = {
                            activeDragType = DragType.NONE
                            accumulatedSeekDeltaMs = 0L
                            onDragEnd()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val screenWidth = size.width
                            val screenHeight = size.height

                            // Lock gesture direction and side based on INITIAL touch position
                            if (activeDragType == DragType.NONE) {
                                val dx = abs(dragAmount.x)
                                val dy = abs(dragAmount.y)
                                val downX = initialTouchPos.x

                                // Prevent gesture collision with Android system edge back gestures
                                val isNearEdge = downX < edgeMarginPx || downX > screenWidth - edgeMarginPx

                                if (dy > dx * 1.3f && !isNearEdge) {
                                    activeDragType = if (downX < screenWidth * 0.5f) {
                                        if (brightnessGestureEnabled) DragType.VERTICAL_BRIGHTNESS else DragType.NONE
                                    } else {
                                        if (volumeGestureEnabled) DragType.VERTICAL_VOLUME else DragType.NONE
                                    }
                                } else if (dx > dy * 1.3f) {
                                    activeDragType = if (seekGestureEnabled) DragType.HORIZONTAL_SEEK else DragType.NONE
                                }
                            }

                            when (activeDragType) {
                                DragType.VERTICAL_BRIGHTNESS -> {
                                    val delta = -dragAmount.y / screenHeight
                                    onBrightnessDrag(delta)
                                    totalDragDistance += abs(dragAmount.y)
                                    if (totalDragDistance > screenHeight * 0.05f) {
                                        totalDragDistance = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                DragType.VERTICAL_VOLUME -> {
                                    val delta = -dragAmount.y / screenHeight
                                    onVolumeDrag(delta)
                                    totalDragDistance += abs(dragAmount.y)
                                    if (totalDragDistance > screenHeight * 0.05f) {
                                        totalDragDistance = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                DragType.HORIZONTAL_SEEK -> {
                                    // Fine scrubbing: vertical displacement from touch origin scales scrub speed
                                    val verticalDisplacement = abs(change.position.y - initialTouchPos.y)
                                    val speedMultiplier = when {
                                        verticalDisplacement > screenHeight * 0.35f -> 0.15f
                                        verticalDisplacement > screenHeight * 0.20f -> 0.35f
                                        verticalDisplacement > screenHeight * 0.10f -> 0.60f
                                        else -> 1.0f
                                    }
                                    val normalizedDelta = (dragAmount.x / screenWidth) * speedMultiplier
                                    val stepMs = (normalizedDelta * 90_000L).toLong() // 90s scrub range at 1x
                                    val prev10s = (accumulatedSeekDeltaMs / 10_000L)
                                    accumulatedSeekDeltaMs += stepMs
                                    val new10s = (accumulatedSeekDeltaMs / 10_000L)
                                    if (prev10s != new10s) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSeekDrag(accumulatedSeekDeltaMs)
                                }
                                DragType.NONE -> {
                                    // No action
                                }
                            }
                        },
                    )
                }
            }
            .pointerInput(isLocked, doubleTapSeekSeconds) {
                if (isLocked) {
                    detectTapGestures(
                        onTap = { onSingleTap() },
                    )
                } else {
                    detectTapGestures(
                        onPress = {
                            var isFastForwarding = false
                            val holdJob = coroutineScope.launch {
                                kotlinx.coroutines.delay(450L)
                                isFastForwarding = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onFastForwardStart()
                            }
                            tryAwaitRelease()
                            holdJob.cancel()
                            if (isFastForwarding) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFastForwardEnd()
                            }
                        },
                        onTap = { onSingleTap() },
                        onDoubleTap = { offset ->
                            val screenWidth = size.width
                            if (offset.x < screenWidth * 0.4f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDoubleTapSeek((-doubleTapSeekSeconds).seconds)
                            } else if (offset.x > screenWidth * 0.6f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDoubleTapSeek(doubleTapSeekSeconds.seconds)
                            }
                        },
                    )
                }
            }
            .pointerInput(isLocked) {
                if (!isLocked) {
                    awaitPointerEventScope {
                        var lastTwoFingerTapTime = 0L
                        var isTransforming = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val downChanges = event.changes.filter { it.pressed }
                            if (downChanges.size >= 2) {
                                val p1 = downChanges[0].position
                                val p2 = downChanges[1].position
                                val prevP1 = downChanges[0].previousPosition
                                val prevP2 = downChanges[1].previousPosition
                                val currentDist = (p1 - p2).getDistance()
                                val prevDist = (prevP1 - prevP2).getDistance()
                                val panDelta = ((p1 + p2) / 2f) - ((prevP1 + prevP2) / 2f)

                                if (prevDist > 8f) {
                                    val factor = currentDist / prevDist
                                    if (abs(factor - 1f) > 0.005f || panDelta.getDistance() > 2f) {
                                        isTransforming = true
                                        onTransform?.invoke(factor, panDelta)
                                        if (factor > 1.25f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPinchZoomIn?.invoke()
                                        } else if (factor < 0.75f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPinchZoomOut?.invoke()
                                        }
                                    }
                                }
                            } else {
                                if (isTransforming) {
                                    isTransforming = false
                                    onTransformEnd?.invoke()
                                }
                                val previousDownCount = event.changes.count { !it.pressed && it.previousPressed }
                                if (previousDownCount >= 2) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTwoFingerTapTime in 60L..420L) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onTwoFingerDoubleTap?.invoke()
                                        lastTwoFingerTapTime = 0L
                                    } else {
                                        lastTwoFingerTapTime = now
                                    }
                                }
                            }
                        }
                    }
                }
            },
    )
}
