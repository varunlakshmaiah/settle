package dev.oneos.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.oneos.launcher.R
import dev.oneos.launcher.data.ThemeName

// Atkinson Hyperlegible Next is under the SIL Open Font License 1.1 (TH-6). Its licence text is in assets/licenses.
// A variable font draws at its default weight unless the axis is set, as in Ticket.
private fun weighted(weight: Int) = Font(R.font.atkinson_hyperlegible, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

private val Atkinson = FontFamily(
    weighted(400),
    weighted(700),
)

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = Atkinson, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

/**
 * The easiest to read: the largest type of any theme, black on warm white, one deep blue, and
 * outlines heavy enough to see without glasses. For older eyes and low vision.
 */
val clear = OneTheme(
    name = ThemeName.Clear,
    colors = OneColors(
        // The line outlines every container, so it is dark, not a hairline grey.
        ground = Color(0xFFFFFDF8), surface = Color(0xFFF1EDE4), line = Color(0xFF6B6B6B),
        ink = Color(0xFF000000), muted = Color(0xFF2E2E2E),
        accent = Color(0xFF0A3D91), onAccent = Color(0xFFFFFFFF), attention = Color(0xFFA0001C),
        action = Color(0xFF0A3D91),
    ),
    type = OneType(
        clock = text(FontWeight.W700, 120, 1f).copy(letterSpacing = (-0.02).em),
        title = text(FontWeight.W700, 44, 1.1f),
        name = text(FontWeight.W700, 38, 1.12f),
        headline = text(FontWeight.W700, 32, 1.15f),
        item = text(FontWeight.W700, 26),
        body = text(FontWeight.W400, 22, 1.4f),
        label = text(FontWeight.W700, 18),
        button = text(FontWeight.W700, 22),
    ),
    shape = OneShape(
        control = RoundedCornerShape(16.dp),
        container = RoundedCornerShape(16.dp),
        field = RoundedCornerShape(12.dp),
        bubbleSent = RoundedCornerShape(16.dp),
        bubbleReceived = RoundedCornerShape(16.dp),
        iconTile = RoundedCornerShape(12.dp),
        face = RoundedCornerShape(percent = 50),
        rule = 2.dp,
        screenPadding = 20.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Ring,
        emphasis = Emphasis.AccentFill,
        lift = 2.dp,
        icon = IconStyle(2.4f),
    ),
    variants = OneVariants(
        rest = RestLayout.Plain,
        // Three faces to a row, the widest cells, so the largest names are not cut at the largest font size (N-5).
        favourites = FavouritesLayout.FaceGrid,
        gestureHint = GestureHint.RuledLine,
    ),
)
