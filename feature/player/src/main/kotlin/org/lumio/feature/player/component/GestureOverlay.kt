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
            .pointerInput(isLocked, anyDragEnabled, volumeGestureEnabled, brightnessGestureEnabled, seekGestureEnabled) {
                if (!isLocked && anyDragEnabled) {
                    var accumulatedSeekDeltaMs = 0L
                    var dragDirectionLocked: Int = 0 // 0 = uncommitted, 1 = vertical, 2 = horizontal
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            accumulatedSeekDeltaMs = 0L
                            dragDirectionLocked = 0
                        },
                        onDragEnd = {
                            isDragging = false
                            accumulatedSeekDeltaMs = 0L
                            dragDirectionLocked = 0
                            onDragEnd()
                        },
                        onDragCancel = {
                            isDragging = false
                            accumulatedSeekDeltaMs = 0L
                            dragDirectionLocked = 0
                            onDragEnd()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val screenWidth = size.width
                            val startX = change.position.x - dragAmount.x

                            if (dragDirectionLocked == 0) {
                                if (Math.abs(dragAmount.y) > Math.abs(dragAmount.x) * 1.1f) {
                                    dragDirectionLocked = 1
                                } else if (Math.abs(dragAmount.x) > Math.abs(dragAmount.y) * 1.1f) {
                                    dragDirectionLocked = 2
                                }
                            }

                            if (dragDirectionLocked == 1) {
                                // Vertical swipe (Brightness on left, Volume on right)
                                val delta = -dragAmount.y / size.height
                                if (startX < screenWidth * 0.5f) {
                                    if (brightnessGestureEnabled) onBrightnessDrag(delta)
                                } else {
                                    if (volumeGestureEnabled) onVolumeDrag(delta)
                                }
                            } else if (dragDirectionLocked == 2) {
                                // Horizontal swipe (Seek)
                                if (seekGestureEnabled) {
                                    accumulatedSeekDeltaMs += (dragAmount.x * 120).toLong()
                                    onSeekDrag(accumulatedSeekDeltaMs)
                                }
                            }
                        },
                    )
                }
            },
    ) {
        // Partitioned tap areas: Center zone triggers onSingleTap immediately without the 300ms double-tap timeout
        androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxSize()) {
            // Left edge: double tap seeks backwards
            Box(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxSize()
                    .pointerInput(isLocked, doubleTapSeekSeconds) {
                        if (isLocked) {
                            detectTapGestures(onTap = { onSingleTap() })
                        } else {
                            detectTapGestures(
                                onTap = { onSingleTap() },
                                onDoubleTap = { onDoubleTapSeek((-doubleTapSeekSeconds).seconds) },
                            )
                        }
                    },
            )

            // Center: Zero latency immediate single tap
            Box(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onSingleTap() })
                    },
            )

            // Right edge: double tap seeks forward
            Box(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxSize()
                    .pointerInput(isLocked, doubleTapSeekSeconds) {
                        if (isLocked) {
                            detectTapGestures(onTap = { onSingleTap() })
                        } else {
                            detectTapGestures(
                                onTap = { onSingleTap() },
                                onDoubleTap = { onDoubleTapSeek(doubleTapSeekSeconds.seconds) },
                            )
                        }
                    },
            )
        }
    }
}
