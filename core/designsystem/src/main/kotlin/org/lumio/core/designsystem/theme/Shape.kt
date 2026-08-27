package org.lumio.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val LumioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Immutable
data class LumioCustomShapes(
    val mediaCard: Shape = RoundedCornerShape(12.dp),
    val posterCard: Shape = RoundedCornerShape(12.dp),
    val pill: Shape = RoundedCornerShape(9999.dp),
    val sheet: Shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
)

val LocalLumioCustomShapes = staticCompositionLocalOf {
    LumioCustomShapes()
}
