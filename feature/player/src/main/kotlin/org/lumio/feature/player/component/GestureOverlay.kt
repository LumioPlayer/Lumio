package org.lumio.feature.player.component

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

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
) {
    var isDragging by remember { mutableStateOf(false) }

    val anyDragEnabled = volumeGestureEnabled || brightnessGestureEnabled || seekGestureEnabled

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isLocked, doubleTapSeekSeconds) {
                if (isLocked) {
                    detectTapGestures(
                        onTap = { onSingleTap() },
                    )
                } else {
                    detectTapGestures(
                        onTap = { onSingleTap() },
                        onDoubleTap = { offset ->
                            val screenWidth = size.width
                            if (offset.x < screenWidth * 0.4f) {
                                onDoubleTapSeek((-doubleTapSeekSeconds).seconds)
                            } else if (offset.x > screenWidth * 0.6f) {
                                onDoubleTapSeek(doubleTapSeekSeconds.seconds)
                            }
                        },
                    )
                }
            }
            .pointerInput(isLocked, anyDragEnabled, volumeGestureEnabled, brightnessGestureEnabled, seekGestureEnabled) {
                if (!isLocked && anyDragEnabled) {
                    var accumulatedSeekDeltaMs = 0L
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            accumulatedSeekDeltaMs = 0L
                        },
                        onDragEnd = {
                            isDragging = false
                            accumulatedSeekDeltaMs = 0L
                            onDragEnd()
                        },
                        onDragCancel = {
                            isDragging = false
                            accumulatedSeekDeltaMs = 0L
                            onDragEnd()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val screenWidth = size.width
                            val startX = change.position.x - dragAmount.x

                            if (Math.abs(dragAmount.y) > Math.abs(dragAmount.x)) {
                                // Vertical swipe (Brightness on left, Volume on right)
                                val delta = -dragAmount.y / size.height
                                if (startX < screenWidth * 0.5f) {
                                    if (brightnessGestureEnabled) onBrightnessDrag(delta)
                                } else {
                                    if (volumeGestureEnabled) onVolumeDrag(delta)
                                }
                            } else {
                                // Horizontal swipe (Seek)
                                if (seekGestureEnabled) {
                                    accumulatedSeekDeltaMs += (dragAmount.x * 150).toLong()
                                    onSeekDrag(accumulatedSeekDeltaMs)
                                }
                            }
                        },
                    )
                }
            },
    )
}
