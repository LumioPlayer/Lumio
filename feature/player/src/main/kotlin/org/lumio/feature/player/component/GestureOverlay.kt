package org.lumio.feature.player.component

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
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
    onDragCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
    doubleTapSeekSeconds: Int = 10,
    volumeGestureEnabled: Boolean = true,
    brightnessGestureEnabled: Boolean = true,
    seekGestureEnabled: Boolean = true,
    onFastForwardStart: () -> Unit = {},
    onFastForwardEnd: () -> Unit = {},
    onTransform: ((zoomFactor: Float, panDelta: Offset) -> Unit)? = null,
    onTransformEnd: (() -> Unit)? = null,
    onTwoFingerDoubleTap: (() -> Unit)? = null,
    onCenterDoubleTap: (() -> Unit)? = null,
    mediaDurationMs: Long = 0L,
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val edgeMarginPx = with(density) { 38.dp.toPx() }
    val dragSlopPx = with(density) { 14.dp.toPx() }

    val anyDragEnabled = volumeGestureEnabled || brightnessGestureEnabled || seekGestureEnabled
    var isMultiTouchActive by remember { mutableStateOf(false) }
    var lastMultiTouchEndTime by remember { mutableLongStateOf(0L) }
    var isDragging by remember { mutableStateOf(false) }
    var lastDragEndTime by remember { mutableLongStateOf(0L) }
    var activeFastForwarding by remember { mutableStateOf(false) }

    val currentViewConfig = LocalViewConfiguration.current
    val snappyViewConfig = remember(currentViewConfig) {
        object : ViewConfiguration by currentViewConfig {
            override val doubleTapTimeoutMillis: Long = 200L
            override val doubleTapMinTimeMillis: Long = 30L
        }
    }

    CompositionLocalProvider(LocalViewConfiguration provides snappyViewConfig) {
        Box(
            modifier = modifier
                .fillMaxSize()
            .pointerInput(isLocked) {
                if (!isLocked) {
                    awaitPointerEventScope {
                        var lastTwoFingerTapTime = 0L
                        var isTransforming = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val downChanges = event.changes.filter { it.pressed }
                            if (downChanges.size >= 2) {
                                isMultiTouchActive = true
                                downChanges.forEach { it.consume() }
                                onDragCancel()

                                val p1 = downChanges[0].position
                                val p2 = downChanges[1].position
                                val prevP1 = downChanges[0].previousPosition
                                val prevP2 = downChanges[1].previousPosition
                                val currentDist = (p1 - p2).getDistance()
                                val prevDist = (prevP1 - prevP2).getDistance()
                                val panDelta = ((p1 + p2) / 2f) - ((prevP1 + prevP2) / 2f)

                                if (prevDist > 6f) {
                                    val factor = currentDist / prevDist
                                    if (abs(factor - 1f) > 0.005f || panDelta.getDistance() > 1.5f) {
                                        isTransforming = true
                                        onTransform?.invoke(factor, panDelta)
                                    }
                                }
                            } else if (isMultiTouchActive) {
                                // Transition phase: Multi-touch was active, now 1 or 0 fingers remain.
                                // Consume all pointer events until the screen is completely released
                                // so trailing single-finger drags or taps are never triggered!
                                event.changes.forEach { it.consume() }
                                if (isTransforming) {
                                    isTransforming = false
                                    onTransformEnd?.invoke()
                                }
                                if (downChanges.isEmpty()) {
                                    isMultiTouchActive = false
                                    lastMultiTouchEndTime = System.currentTimeMillis()
                                }
                            } else {
                                val previousDownCount = event.changes.count { !it.pressed && it.previousPressed }
                                if (previousDownCount >= 2 && !isTransforming) {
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
            }
            .pointerInput(isLocked, anyDragEnabled, volumeGestureEnabled, brightnessGestureEnabled, seekGestureEnabled) {
                if (!isLocked && anyDragEnabled) {
                    var activeDragType = DragType.NONE
                    var initialTouchPos = Offset.Zero
                    var accumulatedSeekDeltaMs = 0L
                    var totalDragDistance = 0f

                    detectDragGestures(
                        onDragStart = { offset ->
                            if (isMultiTouchActive || System.currentTimeMillis() - lastMultiTouchEndTime < 350L) {
                                activeDragType = DragType.NONE
                                accumulatedSeekDeltaMs = 0L
                                isDragging = false
                                onDragCancel()
                                return@detectDragGestures
                            }
                            if (activeFastForwarding) {
                                activeFastForwarding = false
                                onFastForwardEnd()
                            }
                            isDragging = true
                            initialTouchPos = offset
                            activeDragType = DragType.NONE
                            accumulatedSeekDeltaMs = 0L
                            totalDragDistance = 0f
                        },
                        onDragEnd = {
                            isDragging = false
                            lastDragEndTime = System.currentTimeMillis()
                            if (isMultiTouchActive || System.currentTimeMillis() - lastMultiTouchEndTime < 350L || activeDragType == DragType.NONE) {
                                activeDragType = DragType.NONE
                                accumulatedSeekDeltaMs = 0L
                                onDragCancel()
                            } else {
                                activeDragType = DragType.NONE
                                accumulatedSeekDeltaMs = 0L
                                onDragEnd()
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            lastDragEndTime = System.currentTimeMillis()
                            activeDragType = DragType.NONE
                            accumulatedSeekDeltaMs = 0L
                            onDragCancel()
                        },
                        onDrag = { change, dragAmount ->
                            if (isMultiTouchActive || System.currentTimeMillis() - lastMultiTouchEndTime < 350L) {
                                isDragging = false
                                activeDragType = DragType.NONE
                                accumulatedSeekDeltaMs = 0L
                                onDragCancel()
                                return@detectDragGestures
                            }
                            isDragging = true
                            change.consume()
                            val screenWidth = size.width
                            val screenHeight = size.height
                            if (screenWidth <= 0f || screenHeight <= 0f) {
                                return@detectDragGestures
                            }

                            // Lock gesture direction and side based on INITIAL touch position after drag slop
                            if (activeDragType == DragType.NONE) {
                                val dx = abs(dragAmount.x)
                                val dy = abs(dragAmount.y)
                                val downX = initialTouchPos.x

                                totalDragDistance += dragAmount.getDistance()

                                // Prevent gesture collision with Android system edge back gestures
                                val isNearEdge = downX < edgeMarginPx || downX > screenWidth - edgeMarginPx

                                if (totalDragDistance > dragSlopPx) {
                                    if (dy > dx * 1.25f && !isNearEdge) {
                                        activeDragType = if (downX < screenWidth * 0.5f) {
                                            if (brightnessGestureEnabled) DragType.VERTICAL_BRIGHTNESS else DragType.NONE
                                        } else {
                                            if (volumeGestureEnabled) DragType.VERTICAL_VOLUME else DragType.NONE
                                        }
                                    } else if (dx > dy * 1.25f) {
                                        activeDragType = if (seekGestureEnabled) DragType.HORIZONTAL_SEEK else DragType.NONE
                                    }
                                }
                            }

                            if (activeFastForwarding && activeDragType != DragType.NONE) {
                                activeFastForwarding = false
                                onFastForwardEnd()
                            }

                            when (activeDragType) {
                                DragType.VERTICAL_BRIGHTNESS -> {
                                    val delta = -dragAmount.y / (0.30f * screenHeight)
                                    onBrightnessDrag(delta)
                                    totalDragDistance += abs(dragAmount.y)
                                    if (totalDragDistance > screenHeight * 0.03f) {
                                        totalDragDistance = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                DragType.VERTICAL_VOLUME -> {
                                    val delta = -dragAmount.y / (0.30f * screenHeight)
                                    onVolumeDrag(delta)
                                    totalDragDistance += abs(dragAmount.y)
                                    if (totalDragDistance > screenHeight * 0.03f) {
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
                                    val maxScrubRangeMs = if (mediaDurationMs > 0L) {
                                        (mediaDurationMs * 0.08f).toLong().coerceIn(60_000L, 180_000L)
                                    } else {
                                        90_000L
                                    }
                                    val stepMs = (normalizedDelta * maxScrubRangeMs).toLong()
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
                            if (isMultiTouchActive || System.currentTimeMillis() - lastMultiTouchEndTime < 350L || isDragging || System.currentTimeMillis() - lastDragEndTime < 300L) {
                                return@detectTapGestures
                            }
                            val holdJob = coroutineScope.launch {
                                kotlinx.coroutines.delay(450L)
                                if (!isMultiTouchActive && !isDragging && System.currentTimeMillis() - lastMultiTouchEndTime >= 350L && System.currentTimeMillis() - lastDragEndTime >= 300L) {
                                    activeFastForwarding = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onFastForwardStart()
                                }
                            }
                            tryAwaitRelease()
                            holdJob.cancel()
                            if (activeFastForwarding) {
                                activeFastForwarding = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFastForwardEnd()
                            }
                        },
                        onTap = {
                            if (!isMultiTouchActive && !isDragging && System.currentTimeMillis() - lastMultiTouchEndTime >= 350L && System.currentTimeMillis() - lastDragEndTime >= 300L) {
                                onSingleTap()
                            }
                        },
                        onDoubleTap = { offset ->
                            if (!isMultiTouchActive && !isDragging && System.currentTimeMillis() - lastMultiTouchEndTime >= 350L && System.currentTimeMillis() - lastDragEndTime >= 300L) {
                                val screenWidth = size.width
                                if (offset.x < screenWidth * 0.4f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDoubleTapSeek((-doubleTapSeekSeconds).seconds)
                                } else if (offset.x > screenWidth * 0.6f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDoubleTapSeek(doubleTapSeekSeconds.seconds)
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (onCenterDoubleTap != null) {
                                        onCenterDoubleTap()
                                    } else {
                                        onSingleTap()
                                    }
                                }
                            }
                        },
                    )
                }
            },
        )
    }
}
