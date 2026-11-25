package dev.oneos.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.oneos.launcher.R
import dev.oneos.launcher.data.ThemeName

// Archivo is under the SIL Open Font License 1.1 (TH-6). Its licence text is in assets/licenses.
private val Archivo = FontFamily(
    Font(R.font.archivo, FontWeight.W400),
    Font(R.font.archivo, FontWeight.W600),
    Font(R.font.archivo, FontWeight.W800),
)

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = Archivo, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

private val Page = Color(0xFFF3F3F0)
private val Black = Color(0xFF0B0B0B)
private val Corner = RoundedCornerShape(4.dp)

/**
 * Off-white and solid black, no colour at all. State is never shown by colour here: attention is
 * the ink itself, and the mark is a solid block.
 */
val ink = OneTheme(
    name = ThemeName.Ink,
    colors = OneColors(
        ground = Page, surface = Page, line = Black,
        ink = Black, muted = Color(0xFF5A5A57),
        accent = Black, onAccent = Page, attention = Black,
    ),
    type = OneType(
        clock = text(FontWeight.W800, 124, 0.9f).copy(letterSpacing = (-0.048).em),
        title = text(FontWeight.W800, 60, 1f),
        name = text(FontWeight.W800, 44, 1.05f),
        headline = text(FontWeight.W800, 32, 1.08f),
        item = text(FontWeight.W600, 20),
        body = text(FontWeight.W400, 17, 1.45f),
        label = text(FontWeight.W600, 13),
        button = text(FontWeight.W600, 16),
    ),
    shape = OneShape(
        control = Corner,
        container = Corner,
        field = Corner,
        bubbleSent = Corner,
        bubbleReceived = Corner,
        iconTile = Corner,
        face = Corner,
        rule = 2.dp,
        screenPadding = 28.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Inverted,
        emphasis = Emphasis.Inverted,
        icon = IconStyle(2.6f, round = false),
    ),
    variants = OneVariants(
        rest = RestLayout.Page,
        favourites = FavouritesLayout.Tiles,
        gestureHint = GestureHint.RuledLine,
    ),
)
