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

// Fraunces is under the SIL Open Font License 1.1 (TH-6). Its licence text is in assets/licenses.
// A variable font draws at its default weight unless the axis is set, as in Ticket.
private fun weighted(weight: Int) = Font(R.font.fraunces, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

private val Fraunces = FontFamily(
    weighted(400),
    weighted(500),
    weighted(600),
)

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = Fraunces, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

/** Warm cream, sage and terracotta, with a soft serif and rounded cards. For anyone who finds the others cold. */
val garden = OneTheme(
    name = ThemeName.Garden,
    colors = OneColors(
        ground = Color(0xFFF4EFE4), surface = Color(0xFFE9E1CF), line = Color(0xFFD3C7AE),
        ink = Color(0xFF2B2A22), muted = Color(0xFF5C5646),
        accent = Color(0xFF3D6B4F), onAccent = Color(0xFFFFFFFF), attention = Color(0xFFA4432A),
    ),
    type = OneType(
        clock = text(FontWeight.W400, 104, 1f).copy(letterSpacing = (-0.02).em),
        title = text(FontWeight.W500, 44, 1.1f),
        name = text(FontWeight.W500, 36, 1.12f),
        headline = text(FontWeight.W500, 28, 1.15f),
        item = text(FontWeight.W500, 21),
        body = text(FontWeight.W400, 17, 1.45f),
        label = text(FontWeight.W600, 14),
        button = text(FontWeight.W600, 16),
    ),
    shape = OneShape(
        control = RoundedCornerShape(percent = 50),
        container = RoundedCornerShape(24.dp),
        field = RoundedCornerShape(24.dp),
        bubbleSent = RoundedCornerShape(20.dp),
        bubbleReceived = RoundedCornerShape(20.dp),
        iconTile = RoundedCornerShape(14.dp),
        face = RoundedCornerShape(percent = 50),
        rule = 1.dp,
        screenPadding = 24.dp,
        containerStyle = ContainerStyle.Filled,
        attention = AttentionStyle.Dot,
        emphasis = Emphasis.AccentFill,
        lift = 2.dp,
        icon = IconStyle(1.8f),
    ),
    variants = OneVariants(
        rest = RestLayout.CentredCard,
        favourites = FavouritesLayout.FaceGrid,
        gestureHint = GestureHint.Line,
    ),
)
