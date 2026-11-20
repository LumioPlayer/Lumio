package org.lumio.core.designsystem.component.topbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

@Stable
class ScrollDrivenBarState(
    initialVisible: Boolean = true,
) {
    var isBarsVisible by mutableStateOf(initialVisible)
    var forceVisible: Boolean = false

    fun showBars() {
        isBarsVisible = true
    }

    fun hideBars() {
        if (!forceVisible) {
            isBarsVisible = false
        }
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (forceVisible) {
                if (!isBarsVisible) isBarsVisible = true
                return Offset.Zero
            }
            if (available.y < -16f) {
                isBarsVisible = false
            } else if (available.y > 16f) {
                isBarsVisible = true
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberScrollDrivenBarState(
    initialVisible: Boolean = true,
    forceVisible: Boolean = false,
    onVisibilityChange: ((Boolean) -> Unit)? = null,
): ScrollDrivenBarState {
    val state = remember { ScrollDrivenBarState(initialVisible) }
    val currentOnVisibilityChange by rememberUpdatedState(onVisibilityChange)

    SideEffect {
        state.forceVisible = forceVisible
    }

    LaunchedEffect(forceVisible) {
        if (forceVisible) {
            state.showBars()
        }
    }

    LaunchedEffect(state.isBarsVisible) {
        currentOnVisibilityChange?.invoke(state.isBarsVisible)
    }

    return state
}
