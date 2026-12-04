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
    TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

/**
 * Matte warm-stone paper with crisp rules and high-contrast slate ink for low-fatigue reading.
 */
val slate = OneTheme(
    name = ThemeName.Slate,
    colors = OneColors(
        ground = Color(0xFFEAE7DF),
        surface = Color(0xFFDCD8CE),
        line = Color(0xFFB5AFA2),
        ink = Color(0xFF1C1C1A),
        muted = Color(0xFF4B4A45),
        accent = Color(0xFF2B3A42),
        onAccent = Color(0xFFFFFFFF),
        attention = Color(0xFF9E2A2B),
        action = Color(0xFF2B3A42),
    ),
    type = OneType(
        clock = text(FontWeight.W600, 108, 1f).copy(letterSpacing = (-0.025).em, fontFeatureSettings = "tnum"),
        title = text(FontWeight.W600, 42, 1.1f),
        name = text(FontWeight.W500, 32, 1.15f),
        headline = text(FontWeight.W600, 26, 1.15f),
        item = text(FontWeight.W400, 20),
        body = text(FontWeight.W400, 17, 1.4f),
        label = text(FontWeight.W500, 14),
        button = text(FontWeight.W600, 16),
    ),
    shape = OneShape(
        control = RoundedCornerShape(4.dp),
        container = RoundedCornerShape(4.dp),
        field = RoundedCornerShape(4.dp),
        bubbleSent = RoundedCornerShape(6.dp),
        bubbleReceived = RoundedCornerShape(6.dp),
        iconTile = RoundedCornerShape(4.dp),
        face = RoundedCornerShape(4.dp),
        rule = 1.dp,
        screenPadding = 24.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Dot,
        emphasis = Emphasis.LargeType,
        lift = 0.dp,
        icon = IconStyle(1.75f),
    ),
    variants = OneVariants(
        rest = RestLayout.CentredCard,
        favourites = FavouritesLayout.NumberedList,
        gestureHint = GestureHint.RuledLine,
    ),
)
