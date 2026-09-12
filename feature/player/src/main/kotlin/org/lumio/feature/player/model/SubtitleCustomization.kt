package org.lumio.feature.player.model

import androidx.compose.ui.graphics.Color

enum class SubtitleColor(val label: String, val colorHex: String, val composeColor: Color) {
    WHITE("White", "#FFFFFF", Color.White),
    YELLOW("Yellow", "#FFFF00", Color.Yellow),
    CYAN("Cyan", "#00FFFF", Color.Cyan),
    GREEN("Green", "#00FF00", Color.Green),
    RED("Red", "#FF0000", Color.Red);

    companion object {
        fun fromHex(hex: String): SubtitleColor {
            return entries.find { it.colorHex.equals(hex, ignoreCase = true) } ?: WHITE
        }
    }
}

enum class SubtitleBackground(val label: String, val argbColor: Int) {
    NONE("None", 0x00000000),
    SEMI_TRANSPARENT("Semi-transparent", 0x80000000.toInt()),
    OPAQUE("Opaque", 0xFF000000.toInt());

    companion object {
        fun fromLabel(label: String): SubtitleBackground {
            return entries.find { it.label.equals(label, ignoreCase = true) } ?: NONE
        }
    }
}

enum class SubtitleEdgeType(val label: String, val media3Type: Int) {
    NONE("None", 0),
    OUTLINE("Outline", 1),
    SHADOW("Shadow", 2);

    companion object {
        fun fromLabel(label: String): SubtitleEdgeType {
            return entries.find { it.label.equals(label, ignoreCase = true) } ?: OUTLINE
        }
    }
}

enum class SubtitleHorizontalAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right");

    companion object {
        fun fromLabel(label: String): SubtitleHorizontalAlignment {
            return entries.find { it.label.equals(label, ignoreCase = true) } ?: CENTER
        }
    }
}

enum class SubtitleVerticalPlacement(val label: String) {
    BOTTOM("Bottom"),
    MIDDLE("Middle"),
    TOP("Top");

    companion object {
        fun fromLabel(label: String): SubtitleVerticalPlacement {
            return entries.find { it.label.equals(label, ignoreCase = true) } ?: BOTTOM
        }
    }
}

data class SubtitleStyleConfig(
    val fontSizeSp: Int = 18,
    val scale: Float = 1.0f,
    val color: SubtitleColor = SubtitleColor.WHITE,
    val opacity: Float = 1.0f,
    val background: SubtitleBackground = SubtitleBackground.NONE,
    val edgeType: SubtitleEdgeType = SubtitleEdgeType.OUTLINE,
    val horizontalAlignment: SubtitleHorizontalAlignment = SubtitleHorizontalAlignment.CENTER,
    val verticalPlacement: SubtitleVerticalPlacement = SubtitleVerticalPlacement.BOTTOM,
    val verticalOffsetPercent: Int = 0,
) {
    val effectiveSizeSp: Float
        get() = fontSizeSp * scale

    val foregroundArgb: Int
        get() {
            val alpha = (255 * opacity.coerceIn(0.1f, 1.0f)).toInt()
            val baseColor = android.graphics.Color.parseColor(color.colorHex)
            return (alpha shl 24) or (baseColor and 0x00FFFFFF)
        }
}
