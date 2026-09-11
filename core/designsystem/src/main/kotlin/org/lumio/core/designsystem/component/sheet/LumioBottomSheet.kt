package org.lumio.core.designsystem.component.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.theme.LumioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumioBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor: Color = LumioTheme.colors.surfaceContainer,
    content: @Composable ColumnScope.(animateDismiss: () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val animateDismiss: () -> Unit = {
        scope.launch {
            try {
                sheetState.hide()
            } finally {
                onDismissRequest()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = LumioTheme.customShapes.sheet,
        containerColor = containerColor,
        contentColor = LumioTheme.colors.onSurface,
        scrimColor = LumioTheme.colors.scrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = LumioTheme.colors.outlineVariant,
                width = 32.dp,
                height = 4.dp,
            )
        },
        content = {
            content(animateDismiss)
        },
    )
}
