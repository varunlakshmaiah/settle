package dev.oneos.launcher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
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

// Archivo (already bundled for Ink) set at three-quarter width, and Courier Prime Bold.
// Both are under the SIL Open Font License 1.1 (TH-6). Licence texts are in assets/licenses.
private fun narrow(weight: Int) = Font(
    R.font.archivo,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(75f)),
)

private val Narrow = FontFamily(narrow(500), narrow(700))
private val Struck = FontFamily(Font(R.font.courier_prime_bold, FontWeight.W700))

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.25f) =
    TextStyle(fontFamily = Narrow, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

private val Stock = Color(0xFFFFFFFF)
private val Navy = Color(0xFF14235A)

/**
 * A daylight theme. White coupon stock with every word, rule and control in one navy, the clock
 * struck in carbon purple, and one red for the stamp. Text runs a size larger than the other
 * themes so it holds at arm's length in sun.
 */
val ticket = OneTheme(
    name = ThemeName.Ticket,
    colors = OneColors(
        ground = Stock, surface = Stock, line = Navy,
        ink = Navy, muted = Color(0xFF4F5A8A),
        accent = Navy, onAccent = Stock, attention = Color(0xFFC8102E),
        figure = Color(0xFF4B3B8F),
    ),
    type = OneType(
        clock = TextStyle(
            fontFamily = Struck, fontWeight = FontWeight.W700, fontSize = 108.sp, lineHeight = 1.em,
            letterSpacing = (-0.074).em,
        ),
        title = text(FontWeight.W700, 48, 1.05f),
        name = text(FontWeight.W700, 36, 1.1f),
        headline = text(FontWeight.W700, 29, 1.1f),
        item = text(FontWeight.W500, 21),
        body = text(FontWeight.W500, 18, 1.4f),
        // Medium, not bold: a label under a name must not outweigh the name.
        label = text(FontWeight.W500, 15),
        button = text(FontWeight.W700, 17),
    ),
    shape = OneShape(
        control = RectangleShape,
        container = RectangleShape,
        field = RectangleShape,
        bubbleSent = RectangleShape,
        bubbleReceived = RectangleShape,
        iconTile = RectangleShape,
        face = RectangleShape,
        rule = 1.5.dp,
        screenPadding = 22.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Square,
        emphasis = Emphasis.Inverted,
        lift = 4.dp,
        icon = IconStyle(2.1f, round = false),
    ),
    variants = OneVariants(
        rest = RestLayout.Coupon,
        favourites = FavouritesLayout.Stubs,
        gestureHint = GestureHint.Stubs,
    ),
)
