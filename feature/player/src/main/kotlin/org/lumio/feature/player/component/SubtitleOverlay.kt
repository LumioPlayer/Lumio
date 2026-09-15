package org.lumio.feature.player.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.model.SubtitleBackground
import org.lumio.feature.player.model.SubtitleEdgeType
import org.lumio.feature.player.model.SubtitleHorizontalAlignment
import org.lumio.feature.player.model.SubtitleVerticalPlacement

@Composable
fun SubtitleOverlay(
    uiState: PlayerUiState,
    modifier: Modifier = Modifier,
) {
    if (!uiState.isExternalSubtitleActive || uiState.activeSubtitleCueText.isNullOrBlank()) {
        return
    }

    val style = uiState.subtitleStyle
    val cueText = uiState.activeSubtitleCueText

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

    val contentAlignment = when (style.horizontalAlignment) {
        SubtitleHorizontalAlignment.LEFT -> Alignment.Start
        SubtitleHorizontalAlignment.CENTER -> Alignment.CenterHorizontally
        SubtitleHorizontalAlignment.RIGHT -> Alignment.End
    }

    // Offset based on slider
    val offsetPadding = (style.verticalOffsetPercent * 1.5f).dp
    val topPadding = if (style.verticalPlacement == SubtitleVerticalPlacement.TOP) 32.dp + offsetPadding else 16.dp
    val bottomPadding = if (style.verticalPlacement == SubtitleVerticalPlacement.BOTTOM) 36.dp + offsetPadding else 16.dp

    val textColor = style.color.composeColor.copy(alpha = style.opacity.coerceIn(0.1f, 1.0f))

    val shadow = when (style.edgeType) {
        SubtitleEdgeType.NONE -> null
        SubtitleEdgeType.OUTLINE -> Shadow(
            color = Color.Black,
            offset = Offset(0f, 0f),
            blurRadius = 6f,
        )
        SubtitleEdgeType.SHADOW -> Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(3f, 3f),
            blurRadius = 4f,
        )
    }

    val backgroundColor = when (style.background) {
        SubtitleBackground.NONE -> Color.Transparent
        SubtitleBackground.SEMI_TRANSPARENT -> Color.Black.copy(alpha = 0.65f)
        SubtitleBackground.OPAQUE -> Color.Black
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = topPadding, bottom = bottomPadding),
        contentAlignment = verticalAlignment,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f),
            contentAlignment = when (style.horizontalAlignment) {
                SubtitleHorizontalAlignment.LEFT -> Alignment.CenterStart
                SubtitleHorizontalAlignment.CENTER -> Alignment.Center
                SubtitleHorizontalAlignment.RIGHT -> Alignment.CenterEnd
            },
        ) {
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
