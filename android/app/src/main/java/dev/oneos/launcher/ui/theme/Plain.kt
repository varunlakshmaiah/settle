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

// The phone's own sans, so nothing is bundled for this theme and it matches the rest of the phone.
private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

/**
 * A daylight theme, and the plain one: black on white in the system typeface with one blue, to
 * sit alongside stock Android. Heavier and larger than stock so it holds in sun.
 */
val plain = OneTheme(
    name = ThemeName.Plain,
    colors = OneColors(
        // The rule is light, as stock lists have it. Nothing in this theme is outlined with it.
        ground = Color(0xFFFFFFFF), surface = Color(0xFFF0F4F9), line = Color(0xFFC4C7C5),
        ink = Color(0xFF000000), muted = Color(0xFF3C3C3C),
        accent = Color(0xFF0B57D0), onAccent = Color(0xFFFFFFFF), attention = Color(0xFFB3261E),
        // Stock text buttons take the primary colour.
        action = Color(0xFF0B57D0),
    ),
    type = OneType(
        clock = text(FontWeight.W700, 112, 1f).copy(letterSpacing = (-0.027).em),
        title = text(FontWeight.W500, 45, 1.1f),
        name = text(FontWeight.W500, 32, 1.15f),
        headline = text(FontWeight.W500, 28, 1.15f),
        item = text(FontWeight.W400, 20),
        body = text(FontWeight.W400, 17, 1.4f),
        label = text(FontWeight.W500, 14),
        button = text(FontWeight.W500, 16),
    ),
    shape = OneShape(
        control = RoundedCornerShape(percent = 50),
        container = RoundedCornerShape(28.dp),
        field = RoundedCornerShape(28.dp),
        bubbleSent = RoundedCornerShape(20.dp),
        bubbleReceived = RoundedCornerShape(20.dp),
        iconTile = RoundedCornerShape(12.dp),
        face = RoundedCornerShape(percent = 50),
        rule = 1.dp,
        screenPadding = 24.dp,
        containerStyle = ContainerStyle.Filled,
        attention = AttentionStyle.Dot,
        emphasis = Emphasis.LargeType,
        lift = 3.dp,
        icon = IconStyle(2f),
    ),
    variants = OneVariants(
        rest = RestLayout.Plain,
        favourites = FavouritesLayout.Avatars,
        // The plain line, shared with Serif. The standard look has no hint of its own.
        gestureHint = GestureHint.Line,
    ),
)
