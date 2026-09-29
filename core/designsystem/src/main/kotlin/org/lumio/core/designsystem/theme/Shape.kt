package org.lumio.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val LumioShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Immutable
data class LumioCustomShapes(
    val indicator: Shape = RoundedCornerShape(4.dp),
    val control: Shape = RoundedCornerShape(8.dp),
    val mediaCard: Shape = RoundedCornerShape(12.dp),
    val posterCard: Shape = RoundedCornerShape(12.dp),
    val cardLarge: Shape = RoundedCornerShape(16.dp),
    val sheet: Shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    val dock: Shape = RoundedCornerShape(20.dp),
    val pill: Shape = RoundedCornerShape(9999.dp),
)

val LocalLumioCustomShapes = staticCompositionLocalOf {
    LumioCustomShapes()
}
