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
) {
    var isDragging by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isLocked) {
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
                                onDoubleTapSeek((-10).seconds)
                            } else if (offset.x > screenWidth * 0.6f) {
                                onDoubleTapSeek(10.seconds)
                            }
                        },
                    )
                }
            }
            .pointerInput(isLocked) {
                if (!isLocked) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            isDragging = false
                            onDragEnd()
                        },
                        onDragCancel = {
                            isDragging = false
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
                                    onBrightnessDrag(delta)
                                } else {
                                    onVolumeDrag(delta)
                                }
                            } else {
                                // Horizontal swipe (Seek)
                                val seekDeltaMs = (dragAmount.x * 100).toLong()
                                onSeekDrag(seekDeltaMs)
                            }
                        },
                    )
                }
            },
    )
}
