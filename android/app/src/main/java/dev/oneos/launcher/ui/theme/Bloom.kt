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

// Nunito is under the SIL Open Font License 1.1 (TH-6). Its licence text is in assets/licenses.
// A variable font draws at its default weight unless the axis is set, as in Ticket.
private fun weighted(weight: Int) = Font(R.font.nunito, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

private val Nunito = FontFamily(
    weighted(400),
    weighted(700),
    weighted(800),
)

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = Nunito, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

// In the same order as Blocks: the first is for a missed call, the last for a text.
private val Peach = Slab(Color(0xFFFFC9AE), Color(0xFF4A1A06))
private val Lavender = Slab(Color(0xFFDCCBFF), Color(0xFF2B1652))
private val Mint = Slab(Color(0xFFBEEBD2), Color(0xFF0D3B26))
private val Butter = Slab(Color(0xFFFFE9A3), Color(0xFF3E2E00))

/** Soft pastel slabs on blush, with round friendly letters. The Blocks layout, made gentle and light. */
val bloom = OneTheme(
    name = ThemeName.Bloom,
    colors = OneColors(
        ground = Color(0xFFFFF6F1), surface = Color(0xFFFBE4EA), line = Color(0xFFEFC9D3),
        ink = Color(0xFF3B1F3F), muted = Color(0xFF6B4870),
        accent = Color(0xFF9C2F64), onAccent = Color(0xFFFFFFFF), attention = Color(0xFF9C2F64),
        slabs = listOf(Peach, Lavender, Mint, Butter),
    ),
    type = OneType(
        clock = text(FontWeight.W800, 112, 0.95f).copy(letterSpacing = (-0.03).em),
        title = text(FontWeight.W800, 48, 1f),
        name = text(FontWeight.W800, 38, 1.05f),
        headline = text(FontWeight.W800, 30, 1.1f),
        item = text(FontWeight.W700, 20),
        body = text(FontWeight.W400, 17, 1.4f),
        label = text(FontWeight.W700, 14),
        button = text(FontWeight.W700, 16),
    ),
    shape = OneShape(
        control = RoundedCornerShape(percent = 50),
        container = RoundedCornerShape(32.dp),
        field = RoundedCornerShape(28.dp),
        bubbleSent = RoundedCornerShape(24.dp),
        bubbleReceived = RoundedCornerShape(24.dp),
        iconTile = RoundedCornerShape(14.dp),
        face = RoundedCornerShape(32.dp),
        // No lines, as in Blocks. Sections are separated by space.
        rule = 0.dp,
        screenPadding = 16.dp,
        containerStyle = ContainerStyle.Filled,
        attention = AttentionStyle.Dot,
        emphasis = Emphasis.AccentFill,
        lift = 4.dp,
        icon = IconStyle(2.4f),
    ),
    variants = OneVariants(
        rest = RestLayout.Slabs,
        favourites = FavouritesLayout.SlabTiles,
        gestureHint = GestureHint.Tiles,
    ),
)
