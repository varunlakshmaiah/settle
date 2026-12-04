package dev.oneos.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.oneos.launcher.data.ThemeName

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = FontFamily.Monospace, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

/**
 * True-black OLED low-glare cockpit theme in warm amber for night and mount use.
 */
val signal = OneTheme(
    name = ThemeName.Signal,
    colors = OneColors(
        ground = Color(0xFF000000),
        surface = Color(0xFF12120E),
        line = Color(0xFF3D3418),
        ink = Color(0xFFFFB000),
        muted = Color(0xFFC48800),
        accent = Color(0xFFFFB000),
        onAccent = Color(0xFF000000),
        attention = Color(0xFFFF6B4A),
        action = Color(0xFFFFB000),
    ),
    type = OneType(
        clock = text(FontWeight.W700, 96, 1f).copy(letterSpacing = (-0.02).em, fontFeatureSettings = "tnum"),
        title = text(FontWeight.W700, 36, 1.1f),
        name = text(FontWeight.W600, 28, 1.15f),
        headline = text(FontWeight.W600, 22, 1.2f),
        item = text(FontWeight.W500, 18),
        body = text(FontWeight.W400, 16, 1.4f),
        label = text(FontWeight.W500, 13),
        button = text(FontWeight.W700, 15),
    ),
    shape = OneShape(
        control = RoundedCornerShape(8.dp),
        container = RoundedCornerShape(8.dp),
        field = RoundedCornerShape(8.dp),
        bubbleSent = RoundedCornerShape(8.dp),
        bubbleReceived = RoundedCornerShape(8.dp),
        iconTile = RoundedCornerShape(8.dp),
        face = RoundedCornerShape(8.dp),
        rule = 1.dp,
        screenPadding = 22.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Dot,
        emphasis = Emphasis.AccentFill,
        lift = 0.dp,
        icon = IconStyle(2f),
    ),
    variants = OneVariants(
        rest = RestLayout.Panel,
        favourites = FavouritesLayout.Tiles,
        gestureHint = GestureHint.Grid,
    ),
)
