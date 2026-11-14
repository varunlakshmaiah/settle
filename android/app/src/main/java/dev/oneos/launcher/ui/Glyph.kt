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

enum class Glyph { Left, Up, Down, Right, Cross, Camera, Backspace, Phone, Message, Copy, Info, Bin, Tag, CallIn, CallOut }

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
            Glyph.Phone -> drawPath(
                Path().apply {
                    moveTo(5 * u, 3 * u)
                    listOf(9 to 3, 11 to 8, 8 to 10, 14 to 16, 16 to 13, 21 to 15, 21 to 19, 19 to 21).forEach { lineTo(it.first * u, it.second * u) }
                    quadraticTo(5 * u, 19 * u, 3 * u, 5 * u)
                    close()
                },
                color, style = stroke,
            )
            Glyph.Message -> {
                drawRoundRect(color, Offset(3 * u, 4 * u), Size(18 * u, 13 * u), CornerRadius(3 * u), stroke)
                line(8 to 17, 7 to 21, 12 to 17)
            }
            Glyph.Copy -> {
                drawRoundRect(color, Offset(9 * u, 9 * u), Size(12 * u, 12 * u), CornerRadius(2 * u), stroke)
                line(9 to 15, 4 to 15, 4 to 4, 15 to 4, 15 to 9)
            }
            Glyph.Info -> {
                drawCircle(color, 9 * u, Offset(12 * u, 12 * u), style = stroke)
                line(12 to 11, 12 to 17)
                drawCircle(color, 1.4f * u, Offset(12 * u, 7.5f * u))
            }
            Glyph.Bin -> {
                line(4 to 6, 20 to 6)
                line(9 to 6, 9 to 3, 15 to 3, 15 to 6)
                line(6 to 6, 7 to 21, 17 to 21, 18 to 6)
                line(10 to 10, 10 to 17)
                line(14 to 10, 14 to 17)
            }
            Glyph.CallIn -> {
                line(18 to 6, 6 to 18)
                line(6 to 10, 6 to 18, 14 to 18)
            }
            Glyph.CallOut -> {
                line(6 to 18, 18 to 6)
                line(10 to 6, 18 to 6, 18 to 14)
            }
            Glyph.Tag -> {
                line(3 to 3, 12 to 3, 21 to 12, 12 to 21, 3 to 12, 3 to 3)
                drawCircle(color, 1.6f * u, Offset(8 * u, 8 * u))
            }
        }
    }
}
