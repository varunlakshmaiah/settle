package dev.oneos.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Glyph { Left, Up, Down, Right, Cross, Camera, Backspace }

/** A small line drawing on a 24 unit grid, matching the mockups. Decorative: label it at the call site. */
@Composable
fun Glyph(glyph: Glyph, color: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val stroke = Stroke(2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(vararg points: Pair<Int, Int>) = drawPath(
            Path().apply {
                moveTo(points[0].first * u, points[0].second * u)
                points.drop(1).forEach { lineTo(it.first * u, it.second * u) }
            },
            color, style = stroke,
        )
        when (glyph) {
            Glyph.Left -> line(15 to 6, 9 to 12, 15 to 18)
            Glyph.Up -> line(6 to 15, 12 to 9, 18 to 15)
            Glyph.Down -> line(6 to 9, 12 to 15, 18 to 9)
            Glyph.Right -> line(9 to 6, 15 to 12, 9 to 18)
            Glyph.Cross -> {
                line(6 to 6, 18 to 18)
                line(18 to 6, 6 to 18)
            }
            Glyph.Backspace -> {
                line(9 to 6, 21 to 6, 21 to 18, 9 to 18, 3 to 12, 9 to 6)
                line(12 to 9, 18 to 15)
                line(18 to 9, 12 to 15)
            }
            Glyph.Camera -> {
                drawRoundRect(color, Offset(3 * u, 7 * u), Size(18 * u, 13 * u), CornerRadius(2 * u), stroke)
                drawCircle(color, 3.5f * u, Offset(12 * u, 13.5f * u), style = stroke)
                line(9 to 7, 10 to 4, 14 to 4, 15 to 7)
            }
        }
    }
}
