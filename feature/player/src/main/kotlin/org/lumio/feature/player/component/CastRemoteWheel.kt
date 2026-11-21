package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.model.PlayerAction
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.seconds

private enum class WheelSector {
    NONE, CENTER, TOP, BOTTOM, LEFT, RIGHT
}

@Composable
fun CastRemoteWheel(
    uiState: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val currentVolume by rememberUpdatedState(uiState.systemVolume)

    var activeSector by remember { mutableStateOf(WheelSector.NONE) }
    var showVolumePill by remember { mutableStateOf(false) }
    var volumePillJob by remember { mutableStateOf<Job?>(null) }
    var lastObservedVolume by remember { mutableFloatStateOf(uiState.systemVolume) }

    LaunchedEffect(uiState.systemVolume) {
        if (abs(uiState.systemVolume - lastObservedVolume) > 0.001f) {
            lastObservedVolume = uiState.systemVolume
            showVolumePill = true
            volumePillJob?.cancel()
            volumePillJob = launch {
                delay(1500L)
                showVolumePill = false
            }
        }
    }

    val topGlow by animateFloatAsState(targetValue = if (activeSector == WheelSector.TOP) 1f else 0f, label = "topGlow")
    val bottomGlow by animateFloatAsState(targetValue = if (activeSector == WheelSector.BOTTOM) 1f else 0f, label = "bottomGlow")
    val leftGlow by animateFloatAsState(targetValue = if (activeSector == WheelSector.LEFT) 1f else 0f, label = "leftGlow")
    val rightGlow by animateFloatAsState(targetValue = if (activeSector == WheelSector.RIGHT) 1f else 0f, label = "rightGlow")

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Floating Volume Pill
        Box(
            modifier = Modifier.height(34.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showVolumePill,
                enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.85f),
                exit = fadeOut(tween(280)) + scaleOut(tween(280), targetScale = 0.85f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1E1E24).copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.systemVolume <= 0.01f || uiState.isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Vol ${(uiState.systemVolume * 100).toInt()}%",
                            style = LumioTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Remote Wheel (260.dp base, proportionally scaling down if constrained)
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
        ) {
            val wheelDiameter = min(260.dp, min(maxWidth, maxHeight))
            val centerDiameter = (wheelDiameter.value * (92f / 260f)).dp

            val outerRadiusPx = with(density) { (wheelDiameter / 2).toPx() }
            val innerRadiusPx = with(density) { (centerDiameter / 2).toPx() }
            val arcStrokePx = with(density) { 3.dp.toPx() }

            Box(
                modifier = Modifier
                    .size(wheelDiameter)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = down.position.x - cx
                            val dy = down.position.y - cy
                            val dist = sqrt(dx * dx + dy * dy)

                            val sector = when {
                                dist <= innerRadiusPx -> WheelSector.CENTER
                                dist <= outerRadiusPx -> {
                                    val theta = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
                                    when {
                                        theta in -135.0..-45.0 -> WheelSector.TOP
                                        theta in 45.0..135.0 -> WheelSector.BOTTOM
                                        theta in -45.0..45.0 -> WheelSector.RIGHT
                                        else -> WheelSector.LEFT
                                    }
                                }
                                else -> WheelSector.NONE
                            }

                            if (sector == WheelSector.NONE) return@awaitEachGesture
                            activeSector = sector
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                            when (sector) {
                                WheelSector.CENTER -> onAction(PlayerAction.TogglePlayPause)
                                WheelSector.TOP -> onAction(PlayerAction.SetVolume((currentVolume + 0.05f).coerceIn(0f, 1f)))
                                WheelSector.BOTTOM -> onAction(PlayerAction.SetVolume((currentVolume - 0.05f).coerceIn(0f, 1f)))
                                WheelSector.RIGHT -> onAction(PlayerAction.SeekBy(10.seconds))
                                WheelSector.LEFT -> onAction(PlayerAction.SeekBy((-10).seconds))
                                WheelSector.NONE -> {}
                            }

                            try {
                                if (sector != WheelSector.CENTER) {
                                    val upOrCancelled = withTimeoutOrNull(350L) {
                                        waitForUpOrCancellation()
                                    }
                                    if (upOrCancelled == null) {
                                        val repeatInterval = if (sector == WheelSector.TOP || sector == WheelSector.BOTTOM) 140L else 300L
                                        while (true) {
                                            val released = withTimeoutOrNull(repeatInterval) {
                                                waitForUpOrCancellation()
                                            }
                                            if (released != null) break
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            when (sector) {
                                                WheelSector.TOP -> onAction(PlayerAction.SetVolume((currentVolume + 0.05f).coerceIn(0f, 1f)))
                                                WheelSector.BOTTOM -> onAction(PlayerAction.SetVolume((currentVolume - 0.05f).coerceIn(0f, 1f)))
                                                WheelSector.RIGHT -> onAction(PlayerAction.SeekBy(10.seconds))
                                                WheelSector.LEFT -> onAction(PlayerAction.SeekBy((-10).seconds))
                                                else -> {}
                                            }
                                        }
                                    }
                                } else {
                                    waitForUpOrCancellation()
                                }
                            } finally {
                                activeSector = WheelSector.NONE
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val primaryColor = LumioTheme.colors.primary

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val centerOffset = Offset(cx, cy)

                    // 1. Base dark wheel surface
                    drawCircle(
                        color = Color(0xFF141418),
                        radius = outerRadiusPx,
                        center = centerOffset,
                    )

                    // 2. Active Sector Tonal Glows
                    val sectorTopLeft = Offset(cx - outerRadiusPx, cy - outerRadiusPx)
                    val sectorSize = Size(outerRadiusPx * 2f, outerRadiusPx * 2f)

                    if (topGlow > 0f) {
                        drawArc(
                            color = primaryColor.copy(alpha = 0.22f * topGlow),
                            startAngle = -135f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = sectorTopLeft,
                            size = sectorSize,
                        )
                    }
                    if (rightGlow > 0f) {
                        drawArc(
                            color = primaryColor.copy(alpha = 0.22f * rightGlow),
                            startAngle = -45f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = sectorTopLeft,
                            size = sectorSize,
                        )
                    }
                    if (bottomGlow > 0f) {
                        drawArc(
                            color = primaryColor.copy(alpha = 0.22f * bottomGlow),
                            startAngle = 45f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = sectorTopLeft,
                            size = sectorSize,
                        )
                    }
                    if (leftGlow > 0f) {
                        drawArc(
                            color = primaryColor.copy(alpha = 0.22f * leftGlow),
                            startAngle = 135f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = sectorTopLeft,
                            size = sectorSize,
                        )
                    }

                    // 3. Radial 1.dp hairline dividers (-135°, -45°, 45°, 135°)
                    val dividerColor = Color.White.copy(alpha = 0.10f)
                    val dividerStrokePx = 1.dp.toPx()
                    val angles = listOf(-135.0, -45.0, 45.0, 135.0)
                    for (deg in angles) {
                        val rad = Math.toRadians(deg)
                        val cosVal = cos(rad).toFloat()
                        val sinVal = sin(rad).toFloat()
                        val start = Offset(cx + innerRadiusPx * cosVal, cy + innerRadiusPx * sinVal)
                        val end = Offset(cx + (outerRadiusPx - arcStrokePx) * cosVal, cy + (outerRadiusPx - arcStrokePx) * sinVal)
                        drawLine(
                            color = dividerColor,
                            start = start,
                            end = end,
                            strokeWidth = dividerStrokePx,
                        )
                    }

                    // 4. Outer Rim Volume Arc
                    val arcPadding = arcStrokePx / 2f
                    val arcRadius = outerRadiusPx - arcPadding
                    val arcTopLeft = Offset(cx - arcRadius, cy - arcRadius)
                    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

                    drawArc(
                        color = Color.White.copy(alpha = 0.08f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = arcStrokePx),
                    )

                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * currentVolume.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = arcStrokePx, cap = StrokeCap.Round),
                    )

                    // 5. Subtle outer border hairline
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        radius = outerRadiusPx,
                        center = centerOffset,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                // Sector Directional Icons
                Box(modifier = Modifier.fillMaxSize()) {
                    // Top (Volume Up)
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Volume Up",
                        tint = if (activeSector == WheelSector.TOP) primaryColor else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 22.dp)
                            .size(24.dp),
                    )

                    // Bottom (Volume Down)
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                        contentDescription = "Volume Down",
                        tint = if (activeSector == WheelSector.BOTTOM) primaryColor else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 22.dp)
                            .size(24.dp),
                    )

                    // Left (Rewind 10s)
                    Icon(
                        imageVector = Icons.Default.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        tint = if (activeSector == WheelSector.LEFT) primaryColor else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 22.dp)
                            .size(26.dp),
                    )

                    // Right (Fast Forward 10s)
                    Icon(
                        imageVector = Icons.Default.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = if (activeSector == WheelSector.RIGHT) primaryColor else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 22.dp)
                            .size(26.dp),
                    )
                }

                // Center Raised Button
                Surface(
                    shape = CircleShape,
                    color = if (activeSector == WheelSector.CENTER) Color(0xFF282834) else Color(0xFF1E1E26),
                    border = BorderStroke(
                        1.5.dp,
                        if (activeSector == WheelSector.CENTER) primaryColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
                    ),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(centerDiameter),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isRemoteBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(34.dp),
                                color = primaryColor,
                                strokeWidth = 3.dp,
                            )
                        } else {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                tint = if (activeSector == WheelSector.CENTER) primaryColor else Color.White,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Remote Wheel Playing")
@Composable
private fun CastRemoteWheelPreview() {
    LumioTheme {
        Surface(color = Color(0xFF0A0A0C)) {
            CastRemoteWheel(
                uiState = PlayerUiState(
                    isCastingMedia = true,
                    isRemotePlaying = true,
                    systemVolume = 0.70f,
                ),
                onAction = {},
            )
        }
    }
}

@Preview(name = "Remote Wheel Buffering")
@Composable
private fun CastRemoteWheelBufferingPreview() {
    LumioTheme {
        Surface(color = Color(0xFF0A0A0C)) {
            CastRemoteWheel(
                uiState = PlayerUiState(
                    isCastingMedia = true,
                    isRemoteBuffering = true,
                    systemVolume = 0.40f,
                ),
                onAction = {},
            )
        }
    }
}
