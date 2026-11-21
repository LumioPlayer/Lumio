package org.lumio.core.designsystem.component.sheet

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumioBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor: Color = LumioTheme.colors.surfaceContainerHigh,
    maxHeight: androidx.compose.ui.unit.Dp? = null,
    dragHandle: @Composable (() -> Unit)? = {
        BottomSheetDefaults.DragHandle(
            color = LumioTheme.colors.outline.copy(alpha = 0.4f),
            width = 32.dp,
            height = 4.dp,
        )
    },
    content: @Composable ColumnScope.() -> Unit,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isSideSheet = isLandscape || configuration.screenWidthDp >= 600

    // Strict Portrait max height: capped cleanly at 55% max height with internal scrolling
    val effectiveMaxHeight = if (isSideSheet) {
        (maxHeight ?: (configuration.screenHeightDp * 0.88f).dp).coerceAtMost((configuration.screenHeightDp * 0.92f).dp)
    } else {
        (maxHeight ?: (configuration.screenHeightDp * 0.55f).dp).coerceAtMost((configuration.screenHeightDp * 0.55f).dp)
    }

    // Side sheet shape is floating rounded 20.dp, portrait uses bottom sheet top corners
    val sheetShape = if (isSideSheet) RoundedCornerShape(20.dp) else LumioTheme.customShapes.sheet
    val effectiveDragHandle = if (isSideSheet) null else dragHandle
    val effectiveContainerColor = if (isSideSheet) containerColor.copy(alpha = 0.92f) else containerColor

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isSideSheet) {
                    Modifier
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .wrapContentWidth(Alignment.End)
                        .widthIn(min = 340.dp, max = 380.dp)
                } else {
                    Modifier
                        .navigationBarsPadding()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = 520.dp)
                }
            ),
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = effectiveContainerColor,
        contentColor = LumioTheme.colors.onSurface,
        tonalElevation = 0.dp,
        scrimColor = if (isSideSheet) Color.Black.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.40f),
        dragHandle = effectiveDragHandle,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSideSheet) {
                            Modifier
                                .widthIn(min = 340.dp, max = 380.dp)
                                .clip(sheetShape)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), sheetShape)
                        } else {
                            Modifier.widthIn(max = 520.dp)
                        }
                    )
                    .heightIn(max = effectiveMaxHeight)
                    .background(effectiveContainerColor),
                content = content,
            )
        },
    )
}

@Composable
fun LumioSheetHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f, fill = false),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun LumioSheetTile(
    title: String,
    subtitle: String? = null,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentColor: Color? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = LumioTheme.customShapes.control,
        color = if (isSelected) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)) else null,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor ?: if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = LumioTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = contentColor ?: if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = LumioTheme.typography.bodySmall,
                        color = contentColor?.copy(alpha = 0.8f) ?: LumioTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailingContent != null) {
                trailingContent()
            } else if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = contentColor ?: LumioTheme.colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
