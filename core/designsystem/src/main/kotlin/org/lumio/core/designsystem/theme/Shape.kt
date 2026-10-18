package org.lumio.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val LumioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Immutable
data class LumioCustomShapes(
    val indicator: Shape = RoundedCornerShape(6.dp),
    val control: Shape = RoundedCornerShape(12.dp),
    val mediaCard: Shape = RoundedCornerShape(16.dp),
    val posterCard: Shape = RoundedCornerShape(16.dp),
    val cardLarge: Shape = RoundedCornerShape(20.dp),
    val sheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    val dock: Shape = RoundedCornerShape(24.dp),
    val pill: Shape = RoundedCornerShape(9999.dp),
)

val LocalLumioCustomShapes = staticCompositionLocalOf {
    LumioCustomShapes()
}
