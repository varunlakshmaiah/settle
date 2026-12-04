package dev.oneos.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.oneos.launcher.R
import dev.oneos.launcher.data.ThemeName

private val SchematicDisplay = FontFamily(
    Font(R.font.space_grotesk, FontWeight.W500),
    Font(R.font.space_grotesk, FontWeight.W600),
)
private val SchematicText = FontFamily(
    Font(R.font.inter, FontWeight.W400),
    Font(R.font.inter, FontWeight.W500),
    Font(R.font.inter, FontWeight.W600),
)
private val SchematicMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.W400),
    Font(R.font.jetbrains_mono, FontWeight.W500),
)

/** A light technical drawing: coordinate rails, bracketed panels and indexed rows. */
val schematic = OneTheme(
    name = ThemeName.Schematic,
    colors = OneColors(
        ground = Color(0xFFF4F1E9), surface = Color(0xFFE8E4D9), line = Color(0xFF9BA4AA),
        ink = Color(0xFF17212B), muted = Color(0xFF556069),
        accent = Color(0xFF2457FF), onAccent = Color(0xFFFFFFFF), attention = Color(0xFFB3321F),
        action = Color(0xFF2457FF),
    ),
    type = OneType(
        clock = TextStyle(
            fontFamily = SchematicDisplay, fontWeight = FontWeight.W500, fontSize = 102.sp, lineHeight = 1.em,
            letterSpacing = (-0.03).em,
        ),
        title = TextStyle(fontFamily = SchematicDisplay, fontWeight = FontWeight.W500, fontSize = 42.sp, lineHeight = 1.1.em),
        name = TextStyle(fontFamily = SchematicDisplay, fontWeight = FontWeight.W500, fontSize = 30.sp, lineHeight = 1.15.em),
        headline = TextStyle(fontFamily = SchematicDisplay, fontWeight = FontWeight.W500, fontSize = 28.sp, lineHeight = 1.2.em),
        item = TextStyle(fontFamily = SchematicText, fontWeight = FontWeight.W400, fontSize = 18.sp),
        body = TextStyle(fontFamily = SchematicText, fontWeight = FontWeight.W400, fontSize = 17.sp, lineHeight = 1.4.em),
        label = TextStyle(fontFamily = SchematicMono, fontWeight = FontWeight.W400, fontSize = 11.sp),
        button = TextStyle(fontFamily = SchematicText, fontWeight = FontWeight.W600, fontSize = 16.sp),
    ),
    shape = OneShape(
        control = RectangleShape,
        container = RectangleShape,
        field = RectangleShape,
        bubbleSent = RectangleShape,
        bubbleReceived = RectangleShape,
        iconTile = RectangleShape,
        face = RoundedCornerShape(percent = 50),
        rule = 1.dp,
        screenPadding = 24.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Ring,
        emphasis = Emphasis.LargeType,
        lift = 0.dp,
        icon = IconStyle(1.8f, round = false),
    ),
    variants = OneVariants(
        rest = RestLayout.Schematic,
        favourites = FavouritesLayout.Ports,
        gestureHint = GestureHint.Coordinates,
    ),
)