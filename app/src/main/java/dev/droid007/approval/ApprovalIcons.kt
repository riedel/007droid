package dev.droid007.approval

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Decorative silhouettes on a 24-unit grid. Their adjacent labels carry the meaning. */
internal enum class Mark(data: String) {
    Brand("M12 0L22 4V11Q22 19 12 24Q2 19 2 11V4Z M12 2.5L4 5.5V11Q4 17 12 21.5Q20 17 20 11V5.5Z M10 16L10.7 11.6A3 3 0 1 1 13.3 11.6L14 16Z"),
    Verified("M12 0L22 4V11Q22 19 12 24Q2 19 2 11V4Z M6 12L10.5 16.5L18.5 8.5L17 7L10.5 13.5L7.5 10.5Z"),
    Add("M11 3H13V11H21V13H13V21H11V13H3V11H11Z"),
    Key("M2 17L10 9A7 7 0 1 1 15 14L13 16H10V19H7V22H2Z M16 6A2 2 0 1 0 20 6A2 2 0 1 0 16 6Z"),
    Laptop("M3 4Q3 3 5 3H19Q21 3 21 5V17H3Z M5 5V15H19V5Z M0 18H9L10 19H14L15 18H24Q24 21 21 21H3Q0 21 0 18Z"),
    Clock("M1 12A11 11 0 1 1 23 12A11 11 0 1 1 1 12 M3 12A9 9 0 1 1 21 12A9 9 0 1 1 3 12 M11 6H13V11.5L17 14L16 16L11 13Z"),
    Info("M1 12A11 11 0 1 1 23 12A11 11 0 1 1 1 12 M3 12A9 9 0 1 1 21 12A9 9 0 1 1 3 12 M11 10H13V18H11Z M10.5 7A1.5 1.5 0 1 1 13.5 7A1.5 1.5 0 1 1 10.5 7"),
    Next("M8 5L15 12L8 19L10 21L19 12L10 3Z"),
    Check("M2 12L9 19L22 6L20 4L9 15L4 10Z"),
    Close("M4 6L6 4L12 10L18 4L20 6L14 12L20 18L18 20L12 14L6 20L4 18L10 12Z"),
    Moon("M12 2A10 10 0 1 0 22 12A8 8 0 0 1 12 2"),
    Sun("M6 12A6 6 0 1 1 18 12A6 6 0 1 1 6 12 M11 0H13V4H11Z M11 20H13V24H11Z M0 11H4V13H0Z M20 11H24V13H20Z M3 4L4 3L7 6L6 7Z M17 18L18 17L21 20L20 21Z M3 20L6 17L7 18L4 21Z M17 6L20 3L21 4L18 7Z");

    val path = PathParser().parsePathString(data).toPath().apply { fillType = PathFillType.EvenOdd }
}

@Composable
internal fun Glyph(mark: Mark, tint: Color = LocalContentColor.current, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        scale(this.size.minDimension / 24f, pivot = Offset.Zero) { drawPath(mark.path, tint) }
    }
}
