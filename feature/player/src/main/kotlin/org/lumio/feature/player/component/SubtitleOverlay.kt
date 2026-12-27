package org.lumio.feature.player.component

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.model.SubtitleBackground
import org.lumio.feature.player.model.SubtitleEdgeType
import org.lumio.feature.player.model.SubtitleHorizontalAlignment
import org.lumio.feature.player.model.SubtitleVerticalPlacement

@Composable
fun SubtitleOverlay(
    uiState: PlayerUiState,
    modifier: Modifier = Modifier,
    onPrevCue: (() -> Unit)? = null,
    onNextCue: (() -> Unit)? = null,
) {
    val primaryCueText = uiState.activeSubtitleCueText
    val primaryCueBitmap = uiState.activeSubtitleCueBitmap
    val secondaryCueText = uiState.activeSecondarySubtitleCueText
    val hasPrimary = (uiState.isExternalSubtitleActive || primaryCueText != null || primaryCueBitmap != null) && (!primaryCueText.isNullOrBlank() || primaryCueBitmap != null)
    val hasSecondary = !secondaryCueText.isNullOrBlank()

    if (!hasPrimary && !hasSecondary) {
        return
    }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var isInspecting by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var totalSwipeX by remember { mutableFloatStateOf(0f) }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    Box(modifier = modifier) {
        // 1. Dual / Secondary Subtitle (Top Bilingual Display)
        if (!secondaryCueText.isNullOrBlank()) {
            val secondaryTopPadding by animateDpAsState(
                targetValue = if (isLandscape && uiState.isControlsVisible) 76.dp else 16.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "secondarySubtitleTopPadding",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = secondaryTopPadding, start = 24.dp, end = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = secondaryCueText,
                        style = TextStyle(
                            color = LumioTheme.colors.primary,
                            fontSize = (uiState.subtitleStyle.effectiveSizeSp * 0.85f).sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            shadow = Shadow(color = Color.Black, blurRadius = 4f),
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // 2. Primary Subtitle (Bottom Display with Tap-to-Inspect)
        val cueText = primaryCueText
        if (!cueText.isNullOrBlank() || primaryCueBitmap != null) {
            val style = uiState.subtitleStyle

            val verticalAlignment = when (style.verticalPlacement) {
                SubtitleVerticalPlacement.TOP -> Alignment.TopCenter
                SubtitleVerticalPlacement.MIDDLE -> Alignment.Center
                SubtitleVerticalPlacement.BOTTOM -> Alignment.BottomCenter
            }

            val textAlign = when (style.horizontalAlignment) {
                SubtitleHorizontalAlignment.LEFT -> TextAlign.Left
                SubtitleHorizontalAlignment.CENTER -> TextAlign.Center
                SubtitleHorizontalAlignment.RIGHT -> TextAlign.Right
            }

            val offsetPadding = (style.verticalOffsetPercent * if (isLandscape) 1.5f else 0.6f).dp
            val controlsBottomElevation = if (uiState.isControlsVisible) (if (isLandscape) 116.dp else 104.dp) else 0.dp
            val controlsTopElevation = if (uiState.isControlsVisible) (if (isLandscape) 64.dp else 56.dp) else 0.dp

            val targetTopPadding = if (style.verticalPlacement == SubtitleVerticalPlacement.TOP) {
                16.dp + offsetPadding + controlsTopElevation
            } else 12.dp

            val targetBottomPadding = if (style.verticalPlacement == SubtitleVerticalPlacement.BOTTOM) {
                16.dp + offsetPadding + controlsBottomElevation
            } else 12.dp

            val animatedTopPadding by animateDpAsState(
                targetValue = targetTopPadding,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "primarySubtitleTopPadding",
            )

            val animatedBottomPadding by animateDpAsState(
                targetValue = targetBottomPadding,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "primarySubtitleBottomPadding",
            )

            val textColor = style.color.composeColor.copy(alpha = style.opacity.coerceIn(0.1f, 1.0f))

            val shadow = when (style.edgeType) {
                SubtitleEdgeType.NONE -> null
                SubtitleEdgeType.OUTLINE -> Shadow(color = Color.Black, offset = Offset(0f, 0f), blurRadius = 6f)
                SubtitleEdgeType.SHADOW -> Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(3f, 3f), blurRadius = 4f)
            }

            val backgroundColor = when (style.background) {
                SubtitleBackground.NONE -> Color.Transparent
                SubtitleBackground.SEMI_TRANSPARENT -> Color.Black.copy(alpha = 0.65f)
                SubtitleBackground.OPAQUE -> Color.Black
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .padding(top = animatedTopPadding, bottom = animatedBottomPadding),
                contentAlignment = verticalAlignment,
            ) {
                Column(
                    horizontalAlignment = when (style.horizontalAlignment) {
                        SubtitleHorizontalAlignment.LEFT -> Alignment.Start
                        SubtitleHorizontalAlignment.CENTER -> Alignment.CenterHorizontally
                        SubtitleHorizontalAlignment.RIGHT -> Alignment.End
                    },
                ) {
                    // Tap-to-Inspect Action Pill
                    AnimatedVisibility(
                        visible = isInspecting && !uiState.isPlaying && !cueText.isNullOrBlank(),
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Black.copy(alpha = 0.92f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.6f)),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            clipboardManager.setText(AnnotatedString(cueText ?: ""))
                                            copiedFeedback = true
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (copiedFeedback) "Copied!" else "Copy",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, cueText ?: "")
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Translate Subtitle"))
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Translate",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f),
                        contentAlignment = when (style.horizontalAlignment) {
                            SubtitleHorizontalAlignment.LEFT -> Alignment.CenterStart
                            SubtitleHorizontalAlignment.CENTER -> Alignment.Center
                            SubtitleHorizontalAlignment.RIGHT -> Alignment.CenterEnd
                        },
                    ) {
                        if (primaryCueBitmap != null) {
                            Image(
                                bitmap = primaryCueBitmap.asImageBitmap(),
                                contentDescription = "Subtitle",
                                modifier = Modifier
                                    .pointerInput(onPrevCue, onNextCue) {
                                        if (onPrevCue != null || onNextCue != null) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { totalSwipeX = 0f },
                                                onDragEnd = {
                                                    if (totalSwipeX > 45f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onNextCue?.invoke()
                                                    } else if (totalSwipeX < -45f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onPrevCue?.invoke()
                                                    }
                                                    totalSwipeX = 0f
                                                },
                                                onDragCancel = { totalSwipeX = 0f },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    totalSwipeX += dragAmount
                                                },
                                            )
                                        }
                                    },
                            )
                        } else if (!cueText.isNullOrBlank()) {
                            Text(
                                text = cueText,
                                style = TextStyle(
                                    color = textColor,
                                    fontSize = style.effectiveSizeSp.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = textAlign,
                                    shadow = shadow,
                                    lineHeight = (style.effectiveSizeSp * 1.3f).sp,
                                ),
                                modifier = Modifier
                                    .pointerInput(onPrevCue, onNextCue) {
                                        if (onPrevCue != null || onNextCue != null) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { totalSwipeX = 0f },
                                                onDragEnd = {
                                                    if (totalSwipeX > 45f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onNextCue?.invoke()
                                                    } else if (totalSwipeX < -45f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onPrevCue?.invoke()
                                                    }
                                                    totalSwipeX = 0f
                                                },
                                                onDragCancel = { totalSwipeX = 0f },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    totalSwipeX += dragAmount
                                                },
                                            )
                                        }
                                    }
                                    .clickable(enabled = !uiState.isPlaying) {
                                        isInspecting = !isInspecting
                                        copiedFeedback = false
                                    }
                                    .then(
                                        if (style.background != SubtitleBackground.NONE) {
                                            Modifier
                                                .background(backgroundColor, shape = RoundedCornerShape(6.dp))
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}
